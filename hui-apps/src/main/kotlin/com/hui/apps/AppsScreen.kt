package com.hui.apps

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.hui.tokens.apps.CameraTokens
import com.hui.tokens.apps.ContactsTokens
import com.hui.tokens.apps.DialerTokens
import com.hui.tokens.apps.FilesTokens
import com.hui.tokens.apps.MessagesTokens
import com.hui.tokens.clock.ClockAlarmTokens
import com.hui.tokens.clock.ClockStopwatchTokens
import com.hui.tokens.clock.ClockTimerTokens
import com.hui.tokens.type.HuiSymbol
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun AppsScreen(id: String, state: AppsState, onBack: () -> Unit, onOpenApp: (String) -> Unit, embedded: Boolean = false) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(top = if (embedded) 0.dp else 40.dp, bottom = if (embedded) 0.dp else 36.dp)) {
            // Top-level Dialer/Messages/Contacts/Files/Camera have no generic app header in the reference
            // (Dialer keypad, Messages list, Contacts list, Files and Camera are full-screen with their own bars).
            if (id != "phone" && id != "messages" && id != "contacts" && id != "photos" && id != "clock" && id != "files" && id != "camera") Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (!state.back(id)) onBack() }) { HuiSymbol("arrow_back") }
                Text(id.replaceFirstChar { it.uppercase() }, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (id == "calculator") IconButton(onClick = { state.calculator.showHistory = !state.calculator.showHistory }) { HuiSymbol("history") }
                if (id == "messages") IconButton(
                    onClick = { state.beginCompose() },
                    modifier = Modifier.semantics { contentDescription = "Start new conversation" },
                ) { HuiSymbol("edit_square") }
            }
            Box(Modifier.weight(1f)) {
                when (id) {
                    "calculator" -> CalculatorScreen(state.calculator)
                    "phone" -> PhoneScreen(state, onOpenApp)
                    "messages" -> MessagesScreen(state, onOpenApp)
                    "clock" -> ClockScreen(state)
                    "camera" -> CameraScreen(state, onOpenApp)
                    "contacts" -> ContactsScreen(state, onOpenApp)
                    "photos" -> PhotosScreen(state)
                    "files" -> FilesScreen(state)
                    "calendar" -> CalendarScreen()
                    "mail" -> LocalInformation("Your inbox is empty", "Mail accounts are not connected to this desktop preview.", "mail")
                    "maps" -> LocalInformation("Explore your area", "Local map preview · Ho Chi Minh City", "map")
                    "browser" -> LocalInformation("Browser", "Web browsing is not connected in this preview.", "language")
                    else -> LocalInformation("App unavailable", "This app is not yet connected.", "apps")
                }
            }
        }
    }
}

@Composable
private fun CalculatorScreen(state: CalculatorState) {
    if (state.showHistory) {
        LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { Text("History", style = MaterialTheme.typography.headlineMedium) }
            if (state.history.isEmpty()) item { Text("No calculations yet") }
            items(state.history.toList()) { (expression, result) -> Surface(Modifier.fillMaxWidth().clickable { state.expression = expression; state.result = ""; state.preview = null; state.refreshPreview(); state.showHistory = false }, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.padding(20.dp)) { Text(expression); Text("= $result", style = MaterialTheme.typography.titleLarge) }
            } }
            item { TextButton(onClick = { state.history.clear() }) { Text("Clear history") } }
        }
        return
    }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) { kotlinx.coroutines.delay(1500); copied = false }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize()) {
            // Display (display_two_line, w375dp-h768dp-port bucket): formula 48-72sp auto-size,
            // result 48sp single line. Formula/result side padding 44dp.
            Column(Modifier.fillMaxWidth().padding(start = 44.dp, end = 44.dp, top = 16.dp, bottom = 32.dp)) {
                Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        state.expression.ifEmpty { "0" },
                        fontSize = formulaFontSize(state.expression.length),
                        lineHeight = formulaFontSize(state.expression.length) * 1.2f,
                        maxLines = 1,
                        modifier = Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = {
                                val pasted = clipboard.getText()?.text?.filter {
                                    it.isDigit() || it in ".+-×÷−^%()!πeE*/ "
                                } ?: ""
                                if (pasted.isNotEmpty()) {
                                    pasted.forEach { ch ->
                                        val key = when (ch) {
                                            '*' -> "×"; '/' -> "÷"; '-' -> "−"
                                            else -> ch.toString()
                                        }
                                        state.press(key)
                                    }
                                }
                            },
                        ).semantics { contentDescription = "Formula" },
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (copied) {
                        Text("Copied", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
                    }
                    Text(
                        state.error ?: state.preview ?: state.result,
                        fontSize = 48.sp, lineHeight = 52.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        color = when {
                            state.error != null -> MaterialTheme.colorScheme.error
                            state.preview != null && state.result.isEmpty() -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f).combinedClickable(
                            onClick = {},
                            onLongClick = {
                                val toCopy = state.result.ifEmpty { state.preview.orEmpty() }
                                if (toCopy.isNotEmpty()) {
                                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(toCopy))
                                    copied = true
                                }
                            },
                        ).semantics { contentDescription = "Result" },
                    )
                }
            }
            if (landscape) {
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    CalculatorNumericPad(state, Modifier.weight(3f))
                    CalculatorOperatorPad(state, Modifier.weight(2f))
                    CalculatorAdvancedPad(state, Modifier.weight(5f))
                }
            } else {
                CalculatorAdvancedPad(state, Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    CalculatorNumericPad(state, Modifier.weight(3f))
                    CalculatorOperatorPad(state, Modifier.weight(2f))
                }
            }
        }
    }
}

private fun formulaFontSize(length: Int): androidx.compose.ui.unit.TextUnit = when {
    length <= 9 -> 72.sp
    length <= 12 -> 64.sp
    length <= 16 -> 56.sp
    else -> 48.sp
}

@Composable
private fun CalcKey(
    label: String, modifier: Modifier = Modifier, textSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    container: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color,
    desc: String, onClick: () -> Unit,
) {
    Button(
        onClick = onClick, modifier = modifier.padding(2.dp).semantics { contentDescription = desc },
        shape = RoundedCornerShape(50), contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) { Text(label, fontSize = textSize, maxLines = 1) }
}

@Composable
private fun CalculatorNumericPad(state: CalculatorState, modifier: Modifier = Modifier) {
    val digitColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val onDigit = MaterialTheme.colorScheme.onSurface
    Column(modifier.fillMaxHeight().padding(2.dp)) {
        listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3")).forEach { row ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                row.forEach { key ->
                    CalcKey(key, Modifier.weight(1f).fillMaxHeight(), 16.sp, digitColor, onDigit, "Calculator $key") { state.press(key) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            CalcKey(".", Modifier.weight(1f).fillMaxHeight(), 16.sp, digitColor, onDigit, "Calculator .") { state.press(".") }
            CalcKey("0", Modifier.weight(1f).fillMaxHeight(), 16.sp, digitColor, onDigit, "Calculator 0") { state.press("0") }
            // Numeric-pad "=" is hidden when the two-column operator pad is present
            // (ExactCalculator keeps a single equals in the operator pad there).
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun CalculatorOperatorPad(state: CalculatorState, modifier: Modifier = Modifier) {
    val opColor = MaterialTheme.colorScheme.secondaryContainer
    val onOp = MaterialTheme.colorScheme.onSurface
    val textColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(modifier.fillMaxHeight().padding(2.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f)) {
            CalcKey("÷", Modifier.weight(1f).fillMaxHeight(), 14.sp, opColor, onOp, "Calculator ÷") { state.press("÷") }
            if (state.expression.isEmpty()) {
                CalcKey("clr", Modifier.weight(1f).fillMaxHeight(), 12.sp, textColor, onOp, "Calculator clr") { state.press("AC") }
            } else {
                CalcKey("del", Modifier.weight(1f).fillMaxHeight(), 12.sp, textColor, onOp, "Calculator del") { state.press("⌫") }
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            CalcKey("×", Modifier.weight(1f).fillMaxHeight(), 14.sp, opColor, onOp, "Calculator ×") { state.press("×") }
            Spacer(Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            CalcKey("−", Modifier.weight(1f).fillMaxHeight(), 14.sp, opColor, onOp, "Calculator −") { state.press("−") }
            Spacer(Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            CalcKey("+", Modifier.weight(1f).fillMaxHeight(), 14.sp, opColor, onOp, "Calculator +") { state.press("+") }
            CalcKey("=", Modifier.weight(1f).fillMaxHeight(), 16.sp, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, "Calculator =") { state.press("=") }
        }
    }
}

@Composable
private fun CalculatorAdvancedPad(state: CalculatorState, modifier: Modifier = Modifier) {
    val advColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val onAdv = MaterialTheme.colorScheme.onSurface
    fun key(label: String, insert: String, desc: String, size: androidx.compose.ui.unit.TextUnit = 14.sp) =
        @Composable { m: Modifier -> CalcKey(label, m, size, advColor, onAdv, desc) { state.press(insert) } }
    val inv = state.inverse
    Column(modifier.padding(2.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp)) {
            CalcKey("inv", Modifier.weight(1f).fillMaxHeight(), 12.sp, advColor, onAdv,
                if (inv) "hide inverse functions" else "show inverse functions") { state.toggleInverse() }
            CalcKey(if (state.degrees) "deg" else "rad", Modifier.weight(1f).fillMaxHeight(), 12.sp, advColor, onAdv,
                if (state.degrees) "switch to radians" else "switch to degrees") { state.toggleDegrees() }
            val trig1 = key(if (inv) "sin\u207B\u00B9" else "sin", if (inv) "asin(" else "sin(", "Calculator fun_sin")
            trig1(Modifier.weight(1f).fillMaxHeight())
            val trig2 = key(if (inv) "cos\u207B\u00B9" else "cos", if (inv) "acos(" else "cos(", "Calculator fun_cos")
            trig2(Modifier.weight(1f).fillMaxHeight())
            val trig3 = key(if (inv) "tan\u207B\u00B9" else "tan", if (inv) "atan(" else "tan(", "Calculator fun_tan")
            trig3(Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().height(48.dp)) {
            val pct = key("%", "%", "Calculator op_pct")
            pct(Modifier.weight(1f).fillMaxHeight())
            val lnKey = key(if (inv) "e\u02E3" else "ln", if (inv) "exp(" else "ln(", "Calculator fun_ln")
            lnKey(Modifier.weight(1f).fillMaxHeight())
            val logKey = key(if (inv) "10\u02E3" else "log", if (inv) "10^(" else "log(", "Calculator fun_log")
            logKey(Modifier.weight(1f).fillMaxHeight())
            val fact = key("!", "!", "Calculator op_fact")
            fact(Modifier.weight(1f).fillMaxHeight())
            val pow = key("^", "^", "Calculator op_pow")
            pow(Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().height(48.dp)) {
            val pi = key("\u03C0", "π", "Calculator const_pi")
            pi(Modifier.weight(1f).fillMaxHeight())
            val eKey = key("e", "e", "Calculator const_e")
            eKey(Modifier.weight(1f).fillMaxHeight())
            val lp = key("(", "(", "Calculator lparen")
            lp(Modifier.weight(1f).fillMaxHeight())
            val rp = key(")", ")", "Calculator rparen")
            rp(Modifier.weight(1f).fillMaxHeight())
            val sq = key(if (inv) "x\u00B2" else "\u221A", if (inv) "^2" else "sqrt(", "Calculator op_sqrt")
            sq(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun PhoneScreen(state: AppsState, onOpenApp: (String) -> Unit) {
    val active = state.call
    if (active != null) {
        InCallScreen(state, active)
        return
    }
    var detailNumber by remember { mutableStateOf<String?>(null) }
    var contactDetail by remember { mutableStateOf<Contact?>(null) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (state.phoneTab) {
                "Favorites" -> PhoneFavoritesTab(state)
                "Recents" -> PhoneRecentsTab(state, onOpenApp, onDetail = { detailNumber = it })
                "Contacts" -> PhoneContactsTab(state, onDetail = { contactDetail = it })
                else -> PhoneKeypadTab(state)
            }
        }
        // Dialer tabs live in the bottom navigation bar, which the reference
        // hides while the Keypad surface is showing (Back returns to Recents).
        if (state.phoneTab != "Keypad") NavigationBar {
            listOf(
                Triple("Favorites", "star", "Favorites"),
                Triple("Recents", "history", "Recents"),
                Triple("Keypad", "dialpad", "Keypad"),
                Triple("Contacts", "person", "Contacts"),
            ).forEach { (tab, icon, label) ->
                NavigationBarItem(
                    selected = state.phoneTab == tab,
                    onClick = { state.phoneTab = tab },
                    icon = { HuiSymbol(icon) },
                    label = { Text(label, maxLines = 1) },
                )
            }
        }
    }
    detailNumber?.let { number ->
        val entries = state.callHistory.filter { it.number == number }
        val label = entries.firstOrNull()?.label ?: number
        AlertDialog(
            onDismissRequest = { detailNumber = null },
            title = { Text(label) },
            text = {
                Column {
                    Text(number, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    entries.forEach { entry ->
                        Text("${entry.outcome} · ${relativeCallTime(entry.timestampMillis)}" +
                            if (entry.durationSeconds > 0) " · ${callDurationLabel(entry.durationSeconds)}" else "",
                            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            detailNumber = null
                            state.placeCall(number)
                        }) { Text("Call back") }
                        TextButton(onClick = {
                            detailNumber = null
                            if (state.composeTo(number)) onOpenApp("messages")
                        }) { Text("Message") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            state.deleteCallLogGroup(number)
                            detailNumber = null
                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { detailNumber = null }) { Text("Close") } },
        )
    }
    contactDetail?.let { contact ->
        AlertDialog(
            onDismissRequest = { contactDetail = null },
            title = { Text(contact.name) },
            text = { Text(contact.number) },
            confirmButton = {
                TextButton(onClick = {
                    contactDetail = null
                    state.placeCall(contact.number)
                }) { Text("Call") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        contactDetail = null
                        if (state.composeTo(contact.number)) onOpenApp("messages")
                    }) { Text("Message") }
                    TextButton(onClick = { contactDetail = null }) { Text("Close") }
                }
            },
        )
    }
}

// Reference avatars show a single initial letter (Google Contacts/Dialer/Messages).
private fun initialsOf(name: String): String =
    name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

private fun relativeCallTime(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    val now = java.time.Instant.ofEpochMilli(System.currentTimeMillis()).atZone(java.time.ZoneId.systemDefault())
    val then = java.time.Instant.ofEpochMilli(timestampMillis).atZone(java.time.ZoneId.systemDefault())
    val timeFormat = java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    return when {
        then.toLocalDate() == now.toLocalDate() -> then.format(timeFormat)
        then.toLocalDate() == now.toLocalDate().minusDays(1) -> "Yesterday ${then.format(timeFormat)}"
        else -> then.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US))
    }
}

private fun callDurationLabel(seconds: Int): String = when {
    seconds <= 0 -> ""
    seconds < 60 -> "$seconds sec"
    seconds < 3600 -> "${seconds / 60} min"
    else -> "${seconds / 3600} h ${(seconds % 3600) / 60} min"
}

@Composable
private fun AvatarInitials(label: String, size: androidx.compose.ui.unit.Dp = 48.dp) {
    val colors = listOf(
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.surfaceContainerHigh,
    )
    Box(Modifier.size(size).clip(CircleShape).background(colors[abs(label.hashCode()) % colors.size]),
        contentAlignment = Alignment.Center) {
        Text(initialsOf(label), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun InCallScreen(state: AppsState, active: PreviewCall) {
    var showKeypad by remember { mutableStateOf(false) }
    var addCallMsg by remember { mutableStateOf(false) }
    val name = state.callerName(active.number)
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AvatarInitials(name, 120.dp)
        Spacer(Modifier.height(16.dp))
        Text(name, style = MaterialTheme.typography.headlineMedium)
        Text(active.number, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val status = when {
            active.held && active.connected -> "On hold"
            active.connected -> formatDuration(state.callElapsedMillis)
            active.incoming -> "Incoming call"
            else -> "Calling…"
        }
        Text(status, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
        if (state.lastDtmf.isNotEmpty()) {
            Text(state.lastDtmf, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
        if (addCallMsg) {
            Text("Add call is unavailable in this preview", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(24.dp))
        if (active.incoming && !active.connected) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Button(
                    onClick = { state.endCall() },
                    modifier = Modifier.size(72.dp).semantics { contentDescription = "Decline" },
                    shape = CircleShape, contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { HuiSymbol("call_end", size = 32.dp, tint = MaterialTheme.colorScheme.onError) }
                Button(
                    onClick = { state.answerCall() },
                    modifier = Modifier.size(72.dp).semantics { contentDescription = "Answer" },
                    shape = CircleShape, contentPadding = PaddingValues(0.dp),
                ) { HuiSymbol("call", size = 32.dp) }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(active.muted, {
                    state.call = active.copy(muted = !active.muted)
                }, label = { Text("Mute") }, modifier = Modifier.semantics { contentDescription = "Mute" })
                FilterChip(showKeypad, { showKeypad = !showKeypad }, label = { Text("Keypad") },
                    modifier = Modifier.semantics { contentDescription = "Keypad" })
                FilterChip(active.speaker, {
                    state.call = active.copy(speaker = !active.speaker)
                }, label = { Text("Speaker") }, modifier = Modifier.semantics { contentDescription = "Speaker" })
                FilterChip(active.held, {
                    state.call = active.copy(held = !active.held)
                }, enabled = active.connected, label = { Text("Hold") }, modifier = Modifier.semantics { contentDescription = "Hold" })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                FilterChip(false, { addCallMsg = true }, label = { Text("Add") },
                    modifier = Modifier.semantics { contentDescription = "Add call" })
                FilterChip(false, {}, enabled = false, label = { Text("Merge") },
                    modifier = Modifier.semantics { contentDescription = "Merge calls" })
            }
            if (showKeypad) {
                Spacer(Modifier.height(16.dp))
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#")).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { digit ->
                            FilledTonalButton(onClick = {
                                if (state.lastDtmf.length < 32) state.lastDtmf += digit
                            }, modifier = Modifier.size(56.dp).semantics { contentDescription = "Digit $digit" },
                                contentPadding = PaddingValues(0.dp), shape = CircleShape) {
                                Text(digit, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { state.endCall() },
                modifier = Modifier.size(72.dp).semantics { contentDescription = "End call" },
                shape = CircleShape, contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { HuiSymbol("call_end", size = 32.dp, tint = MaterialTheme.colorScheme.onError) }
        }
    }
}

@Composable
private fun PhoneKeypadTab(state: AppsState) {
    var voicemailHint by remember { mutableStateOf(false) }
    val letters = mapOf(
        "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO",
        "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    )
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(24.dp))
        Text(
            state.formatDialedNumber(),
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).semantics { contentDescription = "Dialed number" },
            fontSize = 32.sp, textAlign = TextAlign.Center,
        )
        if (voicemailHint) {
            Text("Voicemail is unavailable in this preview", Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val suggestions = state.smartDialSuggestions()
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)) {
            items(suggestions, key = { "suggest_${it.number}" }) { contact ->
                Row(
                    Modifier.fillMaxWidth().clickable { state.placeCall(contact.number) }.padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AvatarInitials(contact.name)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(contact.name, style = MaterialTheme.typography.bodyLarge)
                        Text(contact.number, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        // Keypad panel (reference): surfaceContainer ground with surfaceBright pills.
        Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(horizontal = 16.dp)) {
        Box(Modifier.fillMaxWidth().padding(top = DialerTokens.BACKSPACE_ROW_TOP_PADDING_DP.dp)) {
            IconButton(
                onClick = { state.dialedNumber = state.dialedNumber.dropLast(1); voicemailHint = false },
                enabled = state.dialedNumber.isNotEmpty(),
                modifier = Modifier.align(Alignment.CenterEnd)
                    .semantics { contentDescription = "Delete" },
            ) { HuiSymbol("backspace") }
        }
        // Reference geometry (Google Dialer capture): full-width pill keys, 64dp tall.
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#")).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { digit ->
                    Box(
                        Modifier.weight(1f).height(DialerTokens.KEY_HEIGHT_DP.dp).clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceBright)
                            .combinedClickable(
                                onClick = {
                                    voicemailHint = false
                                    if (state.dialedNumber.length < 32) state.dialedNumber += digit
                                },
                                onLongClick = {
                                    when (digit) {
                                        "0" -> if (state.dialedNumber.length < 32) state.dialedNumber += "+"
                                        "1" -> voicemailHint = true
                                    }
                                },
                            )
                            .semantics { contentDescription = if (digit == "1") "1, voicemail" else "$digit ${letters[digit] ?: ""}".trim() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(digit, fontSize = DialerTokens.KEY_FONT_SP.sp)
                            if (digit == "1") {
                                HuiSymbol("voicemail", size = 14.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else if (digit == "0") {
                                Text("+", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else if (letters[digit] != null) {
                                Text(letters.getValue(digit), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = DialerTokens.CALL_TOP_PADDING_DP.dp, bottom = DialerTokens.CALL_BOTTOM_PADDING_DP.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Reference green measured from the API 36 Dialer capture: core #1E8E3E (avg sampled #239142).
            // Reference (Google Dialer) keeps the green pill enabled-looking even
            // with an empty field; placeCall() itself rejects empty numbers.
            Button(
                onClick = { state.placeCall() },
                modifier = Modifier.width(DialerTokens.CALL_WIDTH_DP.dp).height(DialerTokens.CALL_HEIGHT_DP.dp)
                    .semantics { contentDescription = "Call" },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E8E3E), contentColor = Color.White),
            ) {
                HuiSymbol("call", size = 20.dp)
                Spacer(Modifier.width(6.dp))
                Text("Call", fontSize = 16.sp)
            }
        }
        }
        }
    }
}

@Composable
private fun PhoneRecentsTab(state: AppsState, onOpenApp: (String) -> Unit, onDetail: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(state.recentsQuery, { state.recentsQuery = it }, singleLine = true,
            label = { Text("Search") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { contentDescription = "Search recents" })
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Missed").forEach { filter ->
                FilterChip(state.recentsFilter == filter, { state.recentsFilter = filter }, label = { Text(filter) })
            }
        }
        val groups = state.groupedCallLog()
        LazyColumn(Modifier.fillMaxSize()) {
            if (groups.isEmpty()) {
                item { Text(if (state.callHistory.isEmpty()) "No calls yet" else "No matching calls", Modifier.padding(24.dp)) }
            }
            items(groups, key = { "group_${it.first.number}_${it.first.timestampMillis}" }) { (latest, entries) ->
                val expanded = latest.number in state.expandedRecents
                Column {
                    Row(
                        Modifier.fillMaxWidth().clickable { onDetail(latest.number) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AvatarInitials(latest.label, 48.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(latest.label, style = MaterialTheme.typography.bodyLarge,
                                color = if (latest.outcome == "Missed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                            Text("${latest.outcome} · ${relativeCallTime(latest.timestampMillis)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (latest.outcome == "Missed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (entries.size > 1) {
                            Box(Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center) {
                                Text(entries.size.toString(), style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        if (entries.size > 1) {
                            IconButton(onClick = {
                                if (expanded) state.expandedRecents.remove(latest.number) else state.expandedRecents.add(latest.number)
                            }, modifier = Modifier.semantics { contentDescription = "Expand group" }) {
                                HuiSymbol(if (expanded) "expand_less" else "expand_more")
                            }
                        }
                    }
                    if (expanded) {
                        entries.forEach { entry ->
                            Text(
                                "${entry.outcome} · ${relativeCallTime(entry.timestampMillis)}" +
                                    if (entry.durationSeconds > 0) " · ${callDurationLabel(entry.durationSeconds)}" else "",
                                Modifier.padding(start = 80.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (entry.outcome == "Missed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneFavoritesTab(state: AppsState) {
    Column(Modifier.fillMaxSize()) {
        if (state.contacts.none { it.favorite }) {
            Text("No favorites yet", Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Favorites", style = MaterialTheme.typography.headlineSmall)
        }
        LazyVerticalGrid(columns = GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
            items(state.contacts.filter { it.favorite }, key = { it.id }) { contact ->
                Column(
                    Modifier.fillMaxWidth().combinedClickable(
                        onClick = { state.placeCall(contact.number) },
                        onLongClick = {
                            val index = state.contacts.indexOfFirst { it.id == contact.id }
                            if (index >= 0) state.contacts[index] = contact.copy(favorite = false)
                        },
                    ).semantics { contentDescription = contact.name }.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AvatarInitials(contact.name, 72.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(contact.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(contact.number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PhoneContactsTab(state: AppsState, onDetail: (Contact) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(state.contacts.toList(), key = { it.id }) { contact ->
            Row(
                Modifier.fillMaxWidth().clickable { onDetail(contact) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarInitials(contact.name, 48.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(contact.name, style = MaterialTheme.typography.bodyLarge)
                    Text(contact.number, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (contact.favorite) HuiSymbol("star", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/*
 * Messages ported from pinned AOSP Messaging 82e83d0e95f557c6b192fb4f0746f9a493d53aec
 * (android17-qpr2-release tip; note the AOSP Messaging UI is a frozen legacy
 * surface — Pixel Google Messages parity is pending, see FIDELITY):
 * conversation_list_fragment (list + start-new FAB + empty text),
 * conversation_list_item_view (56dp icon, name/snippet/timestamp, bell,
 * image preview, swipe-to-archive backdrop), conversation_fragment +
 * compose_message_view (attach button, 42dp send area, MMS indicator),
 * conversation_message_view (bubbles + metadata), instants/strings from
 * res/values/strings.xml (start_new_conversation, action_archive/unarchive,
 * action_notification_off/on, action_block, action_call, action_delete,
 * action_people_and_options, sendButtonContentDescription "Send Message",
 * attachMediaButtonContentDescription "Add an attachment",
 * compose_message_view_hint_text "Send message",
 * conversation_list_empty_text, conversation_deleted, blocked_toast_message,
 * archived_toast_message, conversation_list_snippet_picture,
 * conversation_list_item_view_sent_from_you_prefix) and dimens
 * (list padding 16dp, icon 56dp, preview 56dp/3dp radius, message icon 42dp,
 * bubble text 16sp, status 12sp).
 */
@Composable
private fun MessagesScreen(state: AppsState, onOpenApp: (String) -> Unit) {
    val thread = state.conversations.firstOrNull { it.id == state.conversationId }
    Box(Modifier.fillMaxSize()) {
        when {
            state.showConversationDetails && thread != null -> ConversationDetailsScreen(state, thread, onOpenApp)
            state.composing -> NewConversationScreen(state)
            thread == null -> ConversationListScreen(state, onOpenApp)
            else -> ConversationThreadScreen(state, thread, onOpenApp)
        }
        state.messagesMessage?.let { message ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 88.dp, bottom = 16.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.inverseOnSurface, maxLines = 2)
                    if (state.canUndoConversationDelete()) {
                        TextButton(onClick = { state.undoDeleteConversation() }) { Text("Undo") }
                    }
                    IconButton(onClick = { state.messagesMessage = null }) {
                        HuiSymbol("close", size = 18.dp, tint = MaterialTheme.colorScheme.inverseOnSurface)
                    }
                }
            }
        }
    }
}

/** True when the display name is a raw phone number (no contact match). */
private fun isRawNumberName(name: String): Boolean {
    val t = name.trim()
    return t.matches(Regex("^\\+?[\\d(][\\d\\s().\\-]*$")) && t.count { it.isDigit() } >= 7
}

private fun conversationTimeLabel(state: AppsState, thread: Conversation): String {
    val millis = thread.lastActivityMillis
    if (millis < 86_400_000L) return thread.messages.lastOrNull()?.time ?: ""
    val zone = java.time.ZoneId.of("Asia/Ho_Chi_Minh")
    val moment = java.time.Instant.ofEpochMilli(millis).atZone(zone)
    return if (moment.toLocalDate() == state.clockNow.toLocalDate()) {
        moment.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.US))
    } else {
        moment.format(java.time.format.DateTimeFormatter.ofPattern("MMM d", Locale.US))
    }
}

@Composable
private fun ConversationListScreen(state: AppsState, onOpenApp: (String) -> Unit) {
    var showSearch by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (!state.showingArchived) {
                // Google Messages list header (reference): title left, search + account
                // actions right, on a surfaceContainer band distinct from the body.
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Messages", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    IconButton(
                        onClick = { showSearch = !showSearch },
                        modifier = Modifier.semantics { contentDescription = "Search" },
                    ) { HuiSymbol("search") }
                    IconButton(
                        onClick = { onOpenApp("contacts") },
                        modifier = Modifier.semantics { contentDescription = "Account" },
                    ) { HuiSymbol("account_circle") }
                }
            }
            if (state.showingArchived) {
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { state.showingArchived = false },
                        modifier = Modifier.semantics { contentDescription = "Back" },
                    ) { HuiSymbol("arrow_back") }
                    Text("Archived", style = MaterialTheme.typography.titleLarge)
                }
            }
            if (showSearch || state.messageSearch.isNotEmpty()) OutlinedTextField(
                state.messageSearch, { state.messageSearch = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { contentDescription = "Search messages" },
                label = { Text("Search messages") },
                singleLine = true,
                trailingIcon = {
                    if (state.messageSearch.isNotEmpty()) {
                        IconButton(
                            onClick = { state.messageSearch = "" },
                            modifier = Modifier.semantics { contentDescription = "Clear search" },
                        ) { HuiSymbol("close") }
                    }
                },
            )
            // Reference list hides the Archived affordance entirely when no
            // conversations are archived (batch 58).
            if (state.showingArchived || state.conversations.any { it.archived }) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    TextButton(onClick = { state.showingArchived = !state.showingArchived }) {
                        HuiSymbol("archive", size = 18.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.showingArchived) "Inbox" else "Archived")
                    }
                }
            }
            if (state.matchingConversations.isEmpty() && state.messageSearch.isBlank()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (state.showingArchived) "Archived conversations appear here"
                        else "Once you start a new conversation, you'll see it listed here",
                        Modifier.padding(horizontal = 32.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)) {
                    if (state.matchingConversations.isEmpty()) {
                        item(key = "noSearchResults") {
                            Text(
                                "No conversations found",
                                Modifier.fillMaxWidth().padding(32.dp),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(state.matchingConversations, key = { it.id }) { conversation ->
                        ConversationListRow(state, conversation)
                    }
                }
            }
        }
        if (!state.showingArchived) {
            // Reference "Start chat" extended FAB (Google Messages).
            ExtendedFloatingActionButton(
                onClick = { state.beginCompose() },
                modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(end = MessagesTokens.FAB_END_PADDING_DP.dp, bottom = 16.dp)
                    .semantics { contentDescription = "Start new conversation" },
                icon = { HuiSymbol("chat_bubble_outline", size = 24.dp) },
                text = { Text("Start chat") },
            )
        }
    }
}

@Composable
private fun ConversationListRow(state: AppsState, conversation: Conversation) {
    var menuOpen by remember(conversation.id) { mutableStateOf(false) }
    val latest = conversation.messages.lastOrNull()
    val snippet = when {
        latest == null -> "New conversation"
        latest.text.isNotBlank() -> (if (latest.fromMe) "You: " else "") + latest.text
        latest.attachment != null -> "Picture"
        else -> "New conversation"
    }
    Box {
        Row(
            Modifier.fillMaxWidth().combinedClickable(
                onClick = { state.openConversation(conversation.id) },
                onLongClick = { menuOpen = true },
            ).semantics { contentDescription = conversation.name }
                // conversation_list_item_view_padding = 16dp.
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Pixel list avatar is 40dp (MessagesTokens); raw-number threads with
            // no contact name show the orange generic-person avatar.
            if (isRawNumberName(conversation.name)) {
                Box(
                    Modifier.size(MessagesTokens.AVATAR_SIZE_DP.dp).clip(CircleShape)
                        .background(MessagesTokens.UNKNOWN_AVATAR_COLOR),
                    contentAlignment = Alignment.Center,
                ) {
                    HuiSymbol("person", size = 24.dp, tint = Color.White)
                }
            } else {
                AvatarInitials(conversation.name, MessagesTokens.AVATAR_SIZE_DP.dp)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (conversation.muted) {
                        HuiSymbol("notifications_off", size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        conversation.name,
                        Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (conversation.unread) FontWeight.Bold else FontWeight.Normal,
                    )
                    Text(
                        conversationTimeLabel(state, conversation),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        snippet,
                        Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (conversation.unread) FontWeight.Bold else FontWeight.Normal,
                        color = if (conversation.unread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (conversation.unreadCount > 0) {
                        Box(
                            Modifier.size(MessagesTokens.BADGE_SIZE_DP.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .semantics { contentDescription = "Unread message" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 10.sp, lineHeight = 10.sp,
                            )
                        }
                    } else if (conversation.unread) {
                        Box(
                            Modifier.size(10.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .semantics { contentDescription = "Unread message" },
                        )
                    }
                }
            }
            val attachment = latest?.attachment
            if (attachment != null && latest.text.isBlank()) {
                Spacer(Modifier.width(12.dp))
                PreviewScene(
                    attachment.palette,
                    Modifier.size(56.dp).clip(RoundedCornerShape(3.dp)),
                )
            }
        }
        DropdownMenu(menuOpen, { menuOpen = false }) {
            if (conversation.archived) {
                DropdownMenuItem(
                    text = { Text("Unarchive") },
                    leadingIcon = { HuiSymbol("unarchive") },
                    onClick = { state.unarchiveConversation(conversation.id); menuOpen = false },
                )
            } else {
                DropdownMenuItem(
                    text = { Text("Archive") },
                    leadingIcon = { HuiSymbol("archive") },
                    onClick = { state.archiveConversation(conversation.id); menuOpen = false },
                )
            }
            DropdownMenuItem(
                text = { Text(if (conversation.muted) "Turn on notifications" else "Turn off notifications") },
                leadingIcon = { HuiSymbol(if (conversation.muted) "notifications" else "notifications_off") },
                onClick = { state.setConversationMuted(conversation.id, !conversation.muted); menuOpen = false },
            )
            DropdownMenuItem(
                text = { Text(if (conversation.unread) "Mark as read" else "Mark as unread") },
                leadingIcon = { HuiSymbol("mark_email_unread") },
                onClick = {
                    if (conversation.unread) state.openConversation(conversation.id) else state.markConversationUnread(conversation.id)
                    menuOpen = false
                },
            )
            DropdownMenuItem(
                text = { Text("Block") },
                leadingIcon = { HuiSymbol("block") },
                onClick = { state.blockConversation(conversation.id); menuOpen = false },
            )
            DropdownMenuItem(
                text = { Text("Delete") },
                leadingIcon = { HuiSymbol("delete") },
                onClick = { state.deleteConversation(conversation.id); menuOpen = false },
            )
        }
    }
}

@Composable
private fun ConversationThreadScreen(state: AppsState, thread: Conversation, onOpenApp: (String) -> Unit) {
    var attaching by remember(thread.id) { mutableStateOf(false) }
    var overflowOpen by remember(thread.id) { mutableStateOf(false) }
    var showDeleteDialog by remember(thread.id) { mutableStateOf(false) }
    var showBlockDialog by remember(thread.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).clickable { state.showConversationDetails = true }
                    .semantics { contentDescription = thread.name },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Reference thread header: single-line title (raw number or
                // contact name), orange generic avatar for unknown numbers.
                if (isRawNumberName(thread.name)) {
                    Box(
                        Modifier.size(MessagesTokens.AVATAR_SIZE_DP.dp).clip(CircleShape)
                            .background(MessagesTokens.UNKNOWN_AVATAR_COLOR),
                        contentAlignment = Alignment.Center,
                    ) {
                        HuiSymbol("person", size = 24.dp, tint = Color.White)
                    }
                } else {
                    AvatarInitials(thread.name, MessagesTokens.AVATAR_SIZE_DP.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    if (isRawNumberName(thread.name)) thread.number else thread.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = { if (state.placeCall(thread.number)) onOpenApp("phone") },
                modifier = Modifier.semantics { contentDescription = "Make a call" },
            ) { HuiSymbol("call") }
            Box {
                IconButton(
                    onClick = { overflowOpen = true },
                    modifier = Modifier.semantics { contentDescription = "More options" },
                ) { HuiSymbol("more_vert") }
                DropdownMenu(overflowOpen, { overflowOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Details") },
                        leadingIcon = { HuiSymbol("person") },
                        onClick = { state.showConversationDetails = true; overflowOpen = false },
                    )
                    DropdownMenuItem(
                        text = { Text("Archive") },
                        leadingIcon = { HuiSymbol("archive") },
                        onClick = { state.archiveConversation(thread.id); overflowOpen = false },
                    )
                    DropdownMenuItem(
                        text = { Text(if (thread.muted) "Turn on notifications" else "Turn off notifications") },
                        leadingIcon = { HuiSymbol(if (thread.muted) "notifications" else "notifications_off") },
                        onClick = { state.setConversationMuted(thread.id, !thread.muted); overflowOpen = false },
                    )
                    DropdownMenuItem(
                        text = { Text("Block") },
                        leadingIcon = { HuiSymbol("block") },
                        onClick = { showBlockDialog = true; overflowOpen = false },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { HuiSymbol("delete") },
                        onClick = { showDeleteDialog = true; overflowOpen = false },
                    )
                }
            }
        }
        val scroll = rememberScrollState()
        LaunchedEffect(thread.messages.size) { scroll.scrollTo(scroll.maxValue) }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            thread.messages.forEachIndexed { index, message ->
                // Centered timestamp when the clock label changes (reference style).
                if (index == 0 || message.time != thread.messages[index - 1].time) {
                    Text(
                        message.time,
                        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                MessageBubble(state, thread, index, message)
            }
        }
        state.messageAttachment?.let { photo ->
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                PreviewScene(photo.palette, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
                Spacer(Modifier.width(12.dp))
                Text(photo.title, Modifier.weight(1f), maxLines = 1)
                TextButton(onClick = { state.messageAttachment = null }) { Text("Remove photo") }
            }
        }
        if (state.showEmojiPicker) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("😀", "😂", "❤️", "👍", "🎉", "🙏", "😮", "😢").forEach { emoji ->
                    TextButton(onClick = { state.messageDraft += emoji }) { Text(emoji, fontSize = 22.sp) }
                }
            }
        }
        // Reference composer: pill container (attach +, text, emoji, media
        // inside) with a circular voice/send button outside it.
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    IconButton(
                        onClick = { attaching = true },
                        modifier = Modifier.semantics { contentDescription = "Add an attachment" },
                    ) { HuiSymbol("add") }
                    DropdownMenu(attaching, { attaching = false }) {
                        if (state.photos.isEmpty()) DropdownMenuItem(text = { Text("No photos") }, onClick = {}, enabled = false)
                        state.photos.forEach { photo ->
                            DropdownMenuItem(text = { Text(photo.title) }, onClick = {
                                state.messageAttachment = photo
                                attaching = false
                            })
                        }
                    }
                }
                TextField(
                    state.messageDraft, { state.messageDraft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Text message") },
                    maxLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                )
                IconButton(
                    onClick = { state.showEmojiPicker = !state.showEmojiPicker },
                    modifier = Modifier.semantics { contentDescription = "Emoji" },
                ) { HuiSymbol("sentiment_satisfied") }
                IconButton(
                    onClick = { attaching = true },
                    modifier = Modifier.semantics { contentDescription = "Show attach media screen" },
                ) { HuiSymbol("image") }
            }
            Spacer(Modifier.width(8.dp))
            val canSend = state.messageDraft.isNotBlank() || state.messageAttachment != null
            Box(
                Modifier.size(56.dp).clip(CircleShape)
                    .background(if (canSend) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer)
                    .clickable {
                        if (canSend) state.sendMessage()
                        else state.messagesMessage = "Voice messages are unavailable in this preview"
                    }
                    .semantics {
                        contentDescription = if (canSend) "Send Message" else "Show record a voice message screen"
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (canSend) {
                    HuiSymbol("send", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                } else {
                    HuiSymbol("mic", tint = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
        }
    }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            text = { Text("Delete this conversation?") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; state.deleteConversation(thread.id) }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } },
        )
    }
    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("Block ${thread.name}?") },
            text = { Text("You'll continue to receive messages from this number but won't be notified anymore. This conversation will be archived.") },
            confirmButton = {
                TextButton(onClick = { showBlockDialog = false; state.blockConversation(thread.id) }) { Text("Block") }
            },
            dismissButton = { TextButton(onClick = { showBlockDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MessageBubble(state: AppsState, thread: Conversation, index: Int, message: Message) {
    var reacting by remember(thread.id, index) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.fromMe) Alignment.End else Alignment.Start,
    ) {
        Box {
            Surface(
                Modifier.widthIn(max = 280.dp).combinedClickable(
                    onClick = {},
                    onLongClick = { reacting = true },
                ).semantics { contentDescription = message.text.ifBlank { message.attachment?.title ?: "" } },
                shape = RoundedCornerShape(20.dp),
                color = if (message.fromMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    message.attachment?.let { photo ->
                        PreviewScene(photo.palette, Modifier.width(190.dp).height(105.dp).clip(RoundedCornerShape(12.dp)))
                        if (message.text.isNotBlank()) Spacer(Modifier.height(8.dp))
                    }
                    if (message.text.isNotBlank()) {
                        Text(message.text, fontSize = 16.sp)
                    }
                }
            }
            message.reaction?.let { reaction ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 0.dp)
                        .offset(y = 10.dp),
                ) {
                    Text(reaction, Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 14.sp)
                }
            }
            DropdownMenu(reacting, { reacting = false }) {
                state.reactionOptions.forEach { reaction ->
                    DropdownMenuItem(text = { Text(reaction) }, onClick = {
                        state.reactToMessage(thread.id, index, reaction)
                        reacting = false
                    })
                }
            }
        }
    }
}

@Composable
private fun ConversationDetailsScreen(state: AppsState, thread: Conversation, onOpenApp: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { state.showConversationDetails = false },
                modifier = Modifier.semantics { contentDescription = "Back" },
            ) { HuiSymbol("arrow_back") }
            Text("People & options", style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AvatarInitials(thread.name, 96.dp)
            Spacer(Modifier.height(12.dp))
            Text(thread.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(thread.number, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DetailsRow("call", "Make a call") {
            if (state.placeCall(thread.number)) onOpenApp("phone")
        }
        DetailsRow("person", "Add contact") {
            val existing = state.contacts.firstOrNull { it.number == thread.number }
            if (existing != null) {
                state.selectedContact = existing.id
            } else {
                state.openContactEditor(null)
                state.contactEditorNumber = thread.number
            }
            onOpenApp("contacts")
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HuiSymbol(if (thread.muted) "notifications_off" else "notifications")
            Spacer(Modifier.width(16.dp))
            Text(
                if (thread.muted) "Turn on notifications" else "Turn off notifications",
                Modifier.weight(1f),
            )
            Switch(thread.muted, { state.setConversationMuted(thread.id, it) })
        }
        DetailsRow("archive", "Archive") { state.archiveConversation(thread.id) }
        if (thread.blocked) {
            DetailsRow("block", "Unblock") { state.unblockConversation(thread.id) }
        } else {
            DetailsRow("block", "Block") { state.blockConversation(thread.id) }
        }
        DetailsRow("delete", "Delete") { state.deleteConversation(thread.id) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DetailsRow(icon: String, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HuiSymbol(icon)
        Spacer(Modifier.width(16.dp))
        Text(label)
    }
}

@Composable
private fun NewConversationScreen(state: AppsState) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("New conversation", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        // compose contact chips: 36dp height chips, 42dp container.
        if (state.selectedComposeIds.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.selectedComposeIds.mapNotNull { state.contactById(it) }.forEach { contact ->
                    InputChip(
                        selected = true,
                        onClick = { state.toggleComposeRecipient(contact.id) },
                        label = { Text(contact.name) },
                        trailingIcon = { HuiSymbol("close", size = 16.dp) },
                    )
                }
            }
        }
        OutlinedTextField(
            state.newRecipient, { state.newRecipient = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                .semantics { contentDescription = "To" },
            label = { Text("To") },
            singleLine = true,
        )
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(state.composeSuggestions(), key = { it.id }) { contact ->
                Row(
                    Modifier.fillMaxWidth().height(56.dp).clickable { state.toggleComposeRecipient(contact.id) }
                        .semantics { contentDescription = contact.name }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AvatarInitials(contact.name, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(contact.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            contact.number, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                        )
                    }
                    Checkbox(contact.id in state.selectedComposeIds, { state.toggleComposeRecipient(contact.id) })
                }
            }
        }
        Button(
            onClick = { state.startComposedConversation() },
            enabled = state.selectedComposeIds.isNotEmpty() || state.newRecipient.any { it.isDigit() },
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                .semantics { contentDescription = "Start" },
        ) { Text("Start") }
    }
}


@Composable
fun AlarmFiringOverlay(state: AppsState) {
    val alarm = state.firingAlarm() ?: return
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer)) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("%02d:%02d".format(alarm.hour, alarm.minute), style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(12.dp))
            Text(alarm.label, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(48.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                    .clickable { state.snoozeFiring() }
                    .semantics { contentDescription = "Snooze" }, contentAlignment = Alignment.Center) {
                    HuiSymbol("snooze", size = 32.dp, tint = MaterialTheme.colorScheme.primary)
                }
                Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                    .clickable { state.dismissFiring() }
                    .semantics { contentDescription = "Dismiss" }, contentAlignment = Alignment.Center) {
                    HuiSymbol("close", size = 32.dp, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun ClockScreen(state: AppsState) {
    if (state.firingAlarmId != null) {
        AlarmFiringOverlay(state)
        return
    }
    if (state.showAlarmEditor) {
        AlarmEditorScreen(state)
        return
    }
    if (state.showCityPicker) {
        CityPickerScreen(state)
        return
    }
    var editingTimer by remember { mutableStateOf<TimerEntryState?>(null) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // Per-tab titles (reference Google Clock header is the tab name, top-left).
            Text(
                when (state.clockTab) {
                    "Alarm" -> "Alarm"
                    "Timer" -> "Timer"
                    "Stopwatch" -> "Stopwatch"
                    "Bedtime" -> "Bedtime"
                    else -> "Clock"
                },
                Modifier.padding(start = 24.dp, top = 16.dp, bottom = 8.dp),
                style = MaterialTheme.typography.headlineSmall,
            )
            Box(Modifier.weight(1f)) {
                when (state.clockTab) {
                    "Alarm" -> AlarmTab(state)
                    "Timer" -> TimerTab(state, onEdit = { editingTimer = it })
                    "Stopwatch" -> StopwatchTab(state)
                    "Bedtime" -> BedtimeTab(state)
                    else -> ClockTab(state)
                }
            }
            // Google Clock bottom navigation (reference captures).
            NavigationBar {
                listOf(
                    Triple("Alarm", "alarm", "Alarm"),
                    Triple("Clock", "schedule", "Clock"),
                    Triple("Timer", "hourglass_empty", "Timer"),
                    Triple("Stopwatch", "timer", "Stopwatch"),
                    Triple("Bedtime", "bedtime", "Bedtime"),
                ).forEach { (tab, icon, label) ->
                    NavigationBarItem(
                        selected = state.clockTab == tab,
                        onClick = { state.clockTab = tab },
                        icon = { HuiSymbol(icon) },
                        label = { Text(label, maxLines = 1) },
                    )
                }
            }
        }
        // Centered FAB. Alarm tab: 96dp circular FAB (ClockAlarmTokens.FAB_SIZE_DP,
        // measured 95.2dp); bottom padding keeps the measured FAB center when the
        // diameter grows from the previous 56dp FAB. Timer setup pad has no FAB in
        // the reference (digit-entry state), so the Timer FAB only shows with timers.
        val fabAction: Pair<String, () -> Unit>? = when (state.clockTab) {
            "Alarm" -> "Create new alarm" to { state.openAlarmEditor(null) }
            "Timer" -> if (state.timers.isNotEmpty()) "Add timer" to { state.addTimer(5 * 60_000L) } else null
            "Clock" -> "Add city" to { state.setCityPicker(true) }
            else -> null
        }
        if (fabAction != null) {
            if (state.clockTab == "Alarm") {
                FloatingActionButton(
                    onClick = fabAction.second,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = ClockAlarmTokens.FAB_BOTTOM_PADDING_DP.dp)
                        .size(ClockAlarmTokens.FAB_SIZE_DP.dp)
                        .semantics { contentDescription = fabAction.first },
                ) { HuiSymbol("add") }
            } else {
                FloatingActionButton(
                    onClick = fabAction.second,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 104.dp)
                        .semantics { contentDescription = fabAction.first },
                ) { HuiSymbol("add") }
            }
        }
    }
    editingTimer?.let { entry ->
        TimerEditDialog(entry, onDismiss = { editingTimer = null })
    }
}

@Composable
private fun AlarmTab(state: AppsState) {
    if (state.alarms.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(bottom = 96.dp), contentAlignment = Alignment.Center) {
            Text("No alarms", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    // Google Clock alarm cards (Pixel): 28dp-corner surfaceContainer cards with
    // 16dp list padding (ClockAlarmTokens); time top-left with small AM/PM span,
    // expand chevron top-right, label/days bottom-left, switch bottom-right.
    // Disabled alarms render time and label in onSurfaceVariant.
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ClockAlarmTokens.LIST_HORIZONTAL_PADDING_DP.dp,
            end = ClockAlarmTokens.LIST_HORIZONTAL_PADDING_DP.dp,
            top = ClockAlarmTokens.LIST_TOP_PADDING_DP.dp,
            bottom = ClockAlarmTokens.CARD_GAP_DP.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(ClockAlarmTokens.CARD_GAP_DP.dp),
    ) {
        items(state.alarms.toList(), key = { "alarm_${it.id}" }) { alarm ->
            val contentColor = if (alarm.enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
            Card(
                onClick = { state.openAlarmEditor(alarm.id) },
                shape = RoundedCornerShape(ClockAlarmTokens.CARD_CORNER_DP.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier.padding(
                        start = ClockAlarmTokens.CONTENT_HORIZONTAL_PADDING_DP.dp,
                        end = ClockAlarmTokens.CONTENT_HORIZONTAL_PADDING_DP.dp,
                        top = ClockAlarmTokens.CONTENT_TOP_PADDING_DP.dp,
                        bottom = ClockAlarmTokens.CONTENT_BOTTOM_PADDING_DP.dp,
                    ),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            alarmTimeLabel(alarm.hour, alarm.minute),
                            Modifier.weight(1f),
                            fontSize = ClockAlarmTokens.TIME_FONT_SP.sp,
                            lineHeight = ClockAlarmTokens.TIME_FONT_SP.sp,
                            color = contentColor,
                        )
                        Box(
                            Modifier.size(ClockAlarmTokens.CHEVRON_CONTAINER_DP.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { state.openAlarmEditor(alarm.id) }
                                .semantics { contentDescription = "Edit alarm" },
                            contentAlignment = Alignment.Center,
                        ) {
                            HuiSymbol("keyboard_arrow_down", size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            if (alarm.label.isNotBlank()) {
                                Text(
                                    alarm.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = contentColor,
                                )
                            }
                            Text(
                                alarmDaysLabel(alarm.days),
                                fontSize = ClockAlarmTokens.DAYS_FONT_SP.sp,
                                lineHeight = ClockAlarmTokens.DAYS_FONT_SP.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(alarm.enabled, { checked ->
                            val index = state.alarms.indexOfFirst { it.id == alarm.id }
                            if (index >= 0) state.alarms[index] = alarm.copy(enabled = checked)
                        }, modifier = Modifier.semantics { contentDescription = "${alarm.label} alarm" })
                    }
                }
            }
        }
        item { Spacer(Modifier.height(96.dp)) }
    }
}

/** 12-hour alarm time with a smaller AM/PM span (Google Clock en-US format). */
private fun alarmTimeLabel(hour: Int, minute: Int): androidx.compose.ui.text.AnnotatedString {
    val hour12 = (hour + 11) % 12 + 1
    val ampm = if (hour < 12) "AM" else "PM"
    return buildAnnotatedString {
        withStyle(SpanStyle(fontSize = ClockAlarmTokens.TIME_FONT_SP.sp)) {
            append("%d:%02d".format(hour12, minute))
        }
        append(" ")
        withStyle(SpanStyle(fontSize = ClockAlarmTokens.AMPM_FONT_SP.sp)) {
            append(ampm)
        }
    }
}

/** Google Clock repeat summary: full day list, week starting Sunday ("Sun, Sat"). */
private fun alarmDaysLabel(days: Set<Int>): String {
    if (days.isEmpty()) return "One-time"
    val week = listOf(7 to "Sun", 1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat")
    return week.filter { it.first in days }.joinToString(", ") { it.second }
}

@Composable
private fun AlarmEditorScreen(state: AppsState) {
    var showLabelDialog by remember { mutableStateOf(false) }
    var showRingtoneDialog by remember { mutableStateOf(false) }
    var showSnoozeDialog by remember { mutableStateOf(false) }
    val ringtoneOptions = listOf("Pixel Sound (preview)", "Chime (preview)", "Marimba (preview)", "Silent")
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { state.showAlarmEditor = false },
                    modifier = Modifier.semantics { contentDescription = "Cancel" }) { HuiSymbol("close") }
                Text(if (state.editingAlarmId == null) "New alarm" else "Edit alarm", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(state.alarmHour, { state.alarmHour = it.filter(Char::isDigit).take(2) },
                    modifier = Modifier.weight(1f), label = { Text("Hour") }, singleLine = true,
                    isError = state.alarmEditorError != null,
                    supportingText = { if (state.alarmEditorError != null) Text(state.alarmEditorError!!) })
                OutlinedTextField(state.alarmMinute, { state.alarmMinute = it.filter(Char::isDigit).take(2) },
                    modifier = Modifier.weight(1f), label = { Text("Minute") }, singleLine = true,
                    isError = state.alarmEditorError != null)
            }
            Spacer(Modifier.height(24.dp))
            Text("Repeat", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S").forEach { (day, label) ->
                    FilterChip(day in state.alarmDaysDraft, {
                        if (day in state.alarmDaysDraft) state.alarmDaysDraft.remove(day) else state.alarmDaysDraft.add(day)
                    }, label = { Text(label) })
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().clickable { showLabelDialog = true }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Label", style = MaterialTheme.typography.titleMedium)
                    Text(state.alarmLabelDraft, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                HuiSymbol("chevron_right", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth().clickable { showRingtoneDialog = true }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Ringtone", style = MaterialTheme.typography.titleMedium)
                    Text(state.alarmRingtoneDraft, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                HuiSymbol("chevron_right", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Vibrate", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(state.alarmVibrateDraft, { state.alarmVibrateDraft = it },
                    modifier = Modifier.semantics { contentDescription = "Vibrate" })
            }
            Row(Modifier.fillMaxWidth().clickable { showSnoozeDialog = true }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Snooze length", style = MaterialTheme.typography.titleMedium)
                    Text("${state.alarmSnoozeDraft} minutes", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                HuiSymbol("chevron_right", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (state.editingAlarmId != null) {
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = {
                    state.deleteAlarm(state.editingAlarmId!!)
                    state.showAlarmEditor = false
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
            Spacer(Modifier.height(96.dp))
        }
        FloatingActionButton(
            onClick = { state.saveAlarmFromEditor() },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
                .semantics { contentDescription = "Save alarm" },
        ) { HuiSymbol("check") }
    }
    if (showLabelDialog) {
        var text by remember { mutableStateOf(state.alarmLabelDraft) }
        AlertDialog(
            onDismissRequest = { showLabelDialog = false },
            title = { Text("Label") },
            text = {
                OutlinedTextField(text, { text = it.take(40) }, singleLine = true, label = { Text("Alarm label") },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Alarm label" })
            },
            confirmButton = { TextButton(onClick = { state.alarmLabelDraft = text; showLabelDialog = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { showLabelDialog = false }) { Text("Cancel") } },
        )
    }
    if (showRingtoneDialog) {
        AlertDialog(
            onDismissRequest = { showRingtoneDialog = false },
            title = { Text("Ringtone") },
            text = {
                Column {
                    ringtoneOptions.forEach { option ->
                        Row(Modifier.fillMaxWidth().clickable { state.alarmRingtoneDraft = option }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(state.alarmRingtoneDraft == option, { state.alarmRingtoneDraft = option })
                            Text(option, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRingtoneDialog = false }) { Text("OK") } },
        )
    }
    if (showSnoozeDialog) {
        AlertDialog(
            onDismissRequest = { showSnoozeDialog = false },
            title = { Text("Snooze length") },
            text = {
                Column {
                    listOf(5, 10, 15, 20, 30).forEach { minutes ->
                        Row(Modifier.fillMaxWidth().clickable { state.alarmSnoozeDraft = minutes }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(state.alarmSnoozeDraft == minutes, { state.alarmSnoozeDraft = minutes })
                            Text("$minutes minutes", Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSnoozeDialog = false }) { Text("OK") } },
        )
    }
}

@Composable
private fun ClockTab(state: AppsState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        val homeTime = parseClockTime(state.clockTime)
        AnalogClockCanvas(homeTime, Modifier.size(294.dp))
        Spacer(Modifier.height(16.dp))
        Text(state.clockTime, style = androidx.compose.ui.text.TextStyle(fontSize = 90.sp, lineHeight = 96.sp, textAlign = TextAlign.Center))
        Text("Ho Chi Minh City · ${state.clockDate}", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(32.dp))
        state.worldCities.toList().forEach { city ->
            Row(Modifier.fillMaxWidth().height(100.dp), verticalAlignment = Alignment.CenterVertically) {
                val zoned = state.clockNow.atZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
                    .withZoneSameInstant(java.time.ZoneId.of(city.zoneId)).toLocalDateTime()
                AnalogClockCanvas(zoned.toLocalTime(), Modifier.size(100.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(city.label, style = MaterialTheme.typography.titleMedium)
                    Text(zoned.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.US)),
                        style = androidx.compose.ui.text.TextStyle(fontSize = 32.sp, lineHeight = 36.sp))
                    val offset = java.time.ZoneId.of(city.zoneId).rules.getOffset(zoned.atZone(java.time.ZoneId.of(city.zoneId)).toInstant())
                    Text("GMT$offset · ${zoned.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))}",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.worldCities.size > 1) {
                    IconButton(onClick = { state.worldCities.remove(city) },
                        modifier = Modifier.semantics { contentDescription = "Remove city" }) { HuiSymbol("close", size = 20.dp) }
                }
            }
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun CityPickerScreen(state: AppsState) {
    val cities = listOf(
        "Ho Chi Minh City" to "Asia/Ho_Chi_Minh", "Tokyo" to "Asia/Tokyo", "Seoul" to "Asia/Seoul",
        "Singapore" to "Asia/Singapore", "Dubai" to "Asia/Dubai", "London" to "Europe/London",
        "Paris" to "Europe/Paris", "New York" to "America/New_York", "Chicago" to "America/Chicago",
        "Los Angeles" to "America/Los_Angeles", "Sydney" to "Australia/Sydney", "Auckland" to "Pacific/Auckland",
    )
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { state.setCityPicker(false) },
                modifier = Modifier.semantics { contentDescription = "Back" }) { HuiSymbol("arrow_back") }
            Text("Add city", style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(cities, key = { it.second }) { (label, zoneId) ->
                val added = state.worldCities.any { it.zoneId == zoneId }
                Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                        color = if (added) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                    if (added) {
                        HuiSymbol("check", tint = MaterialTheme.colorScheme.primary)
                    } else {
                        TextButton(onClick = {
                            state.worldCities.add(WorldCityState(label, zoneId))
                            state.setCityPicker(false)
                        }) { Text("Add") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalogClockCanvas(time: java.time.LocalTime, modifier: Modifier = Modifier) {
    val stroke = MaterialTheme.colorScheme.onSurface
    val handColor = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(stroke, radius * 0.98f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
        for (hour in 0 until 12) {
            val angle = Math.toRadians((hour * 30 - 90).toDouble())
            val inner = radius * 0.86f
            val outer = radius * 0.94f
            drawLine(stroke,
                Offset(center.x + (inner * kotlin.math.cos(angle)).toFloat(), center.y + (inner * kotlin.math.sin(angle)).toFloat()),
                Offset(center.x + (outer * kotlin.math.cos(angle)).toFloat(), center.y + (outer * kotlin.math.sin(angle)).toFloat()),
                strokeWidth = 3.dp.toPx())
        }
        fun hand(angleDegrees: Double, length: Float, width: androidx.compose.ui.unit.Dp) {
            val angle = Math.toRadians(angleDegrees - 90)
            drawLine(handColor,
                center,
                Offset(center.x + (length * kotlin.math.cos(angle)).toFloat(), center.y + (length * kotlin.math.sin(angle)).toFloat()),
                strokeWidth = width.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        val hourAngle = (time.hour % 12 + time.minute / 60f) * 30f
        hand(hourAngle.toDouble(), radius * 0.52f, 6.dp)
        hand((time.minute * 6).toDouble(), radius * 0.78f, 4.dp)
        drawCircle(accent, 6.dp.toPx(), center)
    }
}

private fun parseClockTime(text: String): java.time.LocalTime {
    val parts = text.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 41
    return java.time.LocalTime.of(h.coerceIn(0, 23), m.coerceIn(0, 59))
}

@Composable
private fun TimerSetupPad(state: AppsState) {
    var digits by remember { mutableStateOf("") }
    val padded = digits.padStart(6, '0')
    val hours = padded.substring(0, 2)
    val minutes = padded.substring(2, 4)
    val seconds = padded.substring(4, 6)
    val totalSeconds = (hours.toIntOrNull() ?: 0) * 3600 + (minutes.toIntOrNull() ?: 0) * 60 + (seconds.toIntOrNull() ?: 0)
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(ClockTimerTokens.PAD_TOP_SPACER_DP.dp))
        // Reference shows "00h 00m 00s" with dimmed leading zeros and unit suffixes.
        Row(verticalAlignment = Alignment.Bottom) {
            TimerUnitText(hours, "h", digits.length > 4)
            Spacer(Modifier.width(16.dp))
            TimerUnitText(minutes, "m", digits.length > 2)
            Spacer(Modifier.width(16.dp))
            TimerUnitText(seconds, "s", digits.isNotEmpty())
        }
        Spacer(Modifier.height(ClockTimerTokens.DISPLAY_TO_PAD_SPACER_DP.dp))
        val rows = listOf(
            listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("00", "0", "del"),
        )
        rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = ClockTimerTokens.KEY_ROW_PADDING_DP.dp),
                horizontalArrangement = Arrangement.spacedBy(ClockTimerTokens.KEY_GAP_DP.dp, Alignment.CenterHorizontally),
            ) {
                row.forEach { key ->
                    val isAction = key == "del"
                    val showPlay = isAction && digits.isNotEmpty()
                    Box(
                        Modifier.size(ClockTimerTokens.KEY_SIZE_DP.dp).clip(CircleShape)
                            .background(
                                when {
                                    showPlay -> MaterialTheme.colorScheme.primaryContainer
                                    isAction -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                },
                            )
                            .clickable {
                                when {
                                    showPlay -> {
                                        val entry = state.addTimer(totalSeconds * 1000L)
                                        state.startTimerEntry(entry)
                                        digits = ""
                                    }
                                    isAction -> digits = digits.dropLast(1)
                                    key == "00" -> if (digits.length <= 4) digits += "00"
                                    else -> if (digits.length < 6) digits += key
                                }
                            }
                            .semantics {
                                contentDescription = when {
                                    showPlay -> "Start timer"
                                    isAction -> "Delete"
                                    else -> key
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isAction) {
                            HuiSymbol(if (showPlay) "play_arrow" else "backspace", size = 24.dp)
                        } else {
                            Text(key, fontSize = ClockTimerTokens.KEY_FONT_SP.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerUnitText(value: String, suffix: String, active: Boolean) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            value,
            fontSize = 56.sp, lineHeight = 60.sp,
            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        )
        Text(
            suffix,
            fontSize = 24.sp, lineHeight = 28.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
}

@Composable
private fun TimerTab(state: AppsState, onEdit: (TimerEntryState) -> Unit) {
    // Reference Timer empty state is a digit-entry pad (00h 00m 00s + circular keys).
    if (state.timers.isEmpty()) {
        TimerSetupPad(state)
        return
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(60_000L to "+1 min", 300_000L to "+5 min", 600_000L to "+10 min", 900_000L to "+15 min", 1_800_000L to "+30 min", 3_600_000L to "+1 hour").forEach { (millis, label) ->
                AssistChip(onClick = { state.addTimer(millis) }, label = { Text(label) })
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
            if (state.timers.isEmpty()) {
                item(key = "timersEmpty") {
                    Text("No timers", Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
            items(state.timers.toList(), key = { "timer_${it.id}" }) { entry ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatDuration(entry.remainingMillis), Modifier.weight(1f),
                            style = androidx.compose.ui.text.TextStyle(fontSize = 32.sp, lineHeight = 36.sp))
                        IconButton(onClick = { state.deleteTimerEntry(entry) },
                            modifier = Modifier.semantics { contentDescription = "Delete timer" }) { HuiSymbol("delete", size = 20.dp) }
                    }
                    Text(when {
                        entry.finished -> "Finished"
                        entry.running -> "Running · ${formatDuration(entry.durationMillis)} total"
                        else -> "Paused · ${formatDuration(entry.durationMillis)} total"
                    }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = {
                            if (entry.running) state.pauseTimerEntry(entry) else state.startTimerEntry(entry)
                        }) { Text(if (entry.running) "Pause" else "Start") }
                        FilledTonalButton(onClick = { state.cancelTimerEntry(entry) }) { Text("Reset") }
                        if (!entry.running) {
                            FilledTonalButton(onClick = { onEdit(entry) }) { Text("Edit") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerEditDialog(entry: TimerEntryState, onDismiss: () -> Unit) {
    var hours by remember(entry) { mutableStateOf((entry.durationMillis / 3_600_000L).toString()) }
    var minutes by remember(entry) { mutableStateOf(((entry.durationMillis / 60_000L) % 60).toString()) }
    var seconds by remember(entry) { mutableStateOf(((entry.durationMillis / 1000L) % 60).toString()) }
    val total = (hours.toLongOrNull() ?: 0) * 3_600_000L + (minutes.toLongOrNull() ?: 0) * 60_000L + (seconds.toLongOrNull() ?: 0) * 1000L
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Timer duration") },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(hours, { hours = it.filter(Char::isDigit).take(2) }, singleLine = true, label = { Text("Hours") },
                    modifier = Modifier.weight(1f).semantics { contentDescription = "Hours" })
                OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(2) }, singleLine = true, label = { Text("Minutes") },
                    modifier = Modifier.weight(1f).semantics { contentDescription = "Minutes" })
                OutlinedTextField(seconds, { seconds = it.filter(Char::isDigit).take(2) }, singleLine = true, label = { Text("Seconds") },
                    modifier = Modifier.weight(1f).semantics { contentDescription = "Seconds" })
            }
        },
        confirmButton = {
            TextButton(enabled = total in 1_000L..86_400_000L, onClick = {
                entry.durationMillis = total
                entry.remainingMillis = total
                entry.finished = false
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun StopwatchTab(state: AppsState) {
    // Reference (Google Clock) stopwatch: thin ring dial, stacked minutes/seconds, big play FAB.
    val millis = state.stopwatchMillis
    val totalSeconds = millis / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val centis = (millis % 1000L) / 10L
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(ClockStopwatchTokens.TOP_SPACER_DP.dp))
        Box(Modifier.size(ClockStopwatchTokens.RING_SIZE_DP.dp), contentAlignment = Alignment.Center) {
            val ringColor = MaterialTheme.colorScheme.outlineVariant
            val handColor = MaterialTheme.colorScheme.primary
            Canvas(Modifier.fillMaxSize()) {
                val strokeWidth = ClockStopwatchTokens.RING_STROKE_DP.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(ringColor, radius, center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth))
                if (millis > 0L) {
                    val angle = Math.toRadians(((millis % 60_000L) / 60_000.0) * 360.0 - 90.0)
                    val dot = Offset(
                        center.x + (radius * kotlin.math.cos(angle)).toFloat(),
                        center.y + (radius * kotlin.math.sin(angle)).toFloat(),
                    )
                    drawCircle(handColor, 7.dp.toPx(), dot)
                    drawLine(handColor, center, dot, strokeWidth = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "%02d".format(minutes),
                    fontSize = 72.sp, lineHeight = 70.sp, fontWeight = FontWeight.Light,
                )
                // Seconds share the minutes ink color in the reference; centiseconds
                // render as a smaller span when running.
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontSize = ClockStopwatchTokens.SECONDS_FONT_SP.sp, fontWeight = FontWeight.Light)) {
                            append("%02d".format(seconds))
                        }
                        if (millis > 0L) {
                            withStyle(SpanStyle(fontSize = ClockStopwatchTokens.CENTIS_FONT_SP.sp, fontWeight = FontWeight.Light)) {
                                append(".%02d".format(centis))
                            }
                        }
                    },
                    lineHeight = 52.sp,
                )
            }
        }
        Spacer(Modifier.height(ClockStopwatchTokens.FAB_GAP_DP.dp))
        val showSideButtons = state.stopwatchRunning || millis > 0L || state.laps.isNotEmpty()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showSideButtons) {
                FilledTonalIconButton(
                    onClick = { state.resetStopwatch() },
                    modifier = Modifier.size(56.dp).semantics { contentDescription = "Reset stopwatch" },
                ) { HuiSymbol("restart_alt") }
            } else {
                Spacer(Modifier.size(56.dp))
            }
            FloatingActionButton(
                onClick = { state.toggleStopwatch() },
                shape = CircleShape,
                modifier = Modifier.size(96.dp).semantics {
                    contentDescription = if (state.stopwatchRunning) "Stop stopwatch" else "Start stopwatch"
                },
            ) {
                HuiSymbol(if (state.stopwatchRunning) "pause" else "play_arrow", size = ClockStopwatchTokens.FAB_ICON_DP.dp)
            }
            if (showSideButtons) {
                FilledTonalIconButton(
                    onClick = { state.lap() },
                    enabled = state.stopwatchRunning,
                    modifier = Modifier.size(56.dp).semantics { contentDescription = "Lap" },
                ) { HuiSymbol("flag") }
            } else {
                Spacer(Modifier.size(56.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        var previous = 0L
        state.laps.forEachIndexed { index, lapMillis ->
            val delta = lapMillis - previous
            previous = lapMillis
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Lap ${index + 1}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatDuration(lapMillis), style = MaterialTheme.typography.bodyLarge)
                    Text("+${formatDuration(delta)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun BedtimeTab(state: AppsState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Bedtime reminder", style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Reminder", Modifier.weight(1f))
            Switch(state.bedtimeEnabled, { enabled ->
                if (enabled && state.bedtimeSchedule == null) state.saveBedtime()
                else state.bedtimeEnabled = enabled
            })
        }
        OutlinedTextField(state.bedtimeDraft, { state.bedtimeDraft = it.take(5) },
            label = { Text("Bedtime (HH:MM)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, isError = state.bedtimeError)
        OutlinedTextField(state.wakeDraft, { state.wakeDraft = it.take(5) },
            label = { Text("Wake time (HH:MM)") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            singleLine = true, isError = state.bedtimeError)
        if (state.bedtimeError) Text("Enter two different times in 24-hour format.", color = MaterialTheme.colorScheme.error)
        Button(onClick = { state.saveBedtime() }, modifier = Modifier.padding(top = 12.dp)) { Text("Save schedule") }
        state.bedtimeSchedule?.let { (start, end) ->
            val minutes = java.time.Duration.between(start, end).toMinutes().let { if (it < 0) it + 1440 else it }
            Text("$start – $end · ${minutes / 60} h ${minutes % 60} min", Modifier.padding(top = 12.dp))
        }
    }
}

fun formatDuration(millis: Long): String {
    val seconds = millis / 1000
    return if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60) else "%02d:%02d".format(seconds / 60, seconds % 60)
}

/*
 * Camera ported from pinned AOSP Camera2 4992f06688d83435f9620f73b77ff011130cf171
 * (android17-qpr2-release tip; Camera2 UI is frozen legacy — Pixel ships the
 * proprietary Google Camera, parity pending a matching Pixel APK, see
 * FIDELITY): activity_main/photo_module (viewfinder + 160dp countdown),
 * mode_selector (16sp labels, 60dp items), mode_options (48dp option targets),
 * dimens (thumbnail 96dp, countdown text), strings (accessibility_shutter_button
 * "Shutter", accessibility_mode_options "Options", pref_camera_timer_title
 * "Countdown timer", pref_camera_flashmode_entry_* Off/Auto/On,
 * pref_camera_hdr_label "HDR", pref_camera_settings_category "Camera settings").
 * HDR/Night Sight/Panorama/Slow Motion mode rows follow the Pixel mode list
 * (functional labels logged in FIDELITY). Viewfinder is the local procedural
 * PreviewScene model (no Camera2 HAL on the desktop host).
 */
@Composable
private fun CameraScreen(state: AppsState, onOpenApp: (String) -> Unit) {
    if (state.showCameraSettings) {
        CameraSettingsScreen(state)
        return
    }
    // Google Camera layout: full-bleed viewfinder with overlaid top controls
    // and a bottom bar over a gradient scrim (Pixel Camera 9.8 resources).
    Box(Modifier.fillMaxSize()) {
        PreviewScene(state.photos.size % 3, Modifier.matchParentSize(), state.cameraZoom, state.cameraFront, state.cameraGrid)
        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { state.cycleFlashMode() },
                modifier = Modifier.semantics { contentDescription = "Flash" },
            ) {
                HuiSymbol(
                    when (state.cameraFlashMode) {
                        "On" -> "flash_on"
                        "Auto" -> "flash_auto"
                        else -> "flash_off"
                    },
                    tint = Color.White,
                )
            }
            Row {
                IconButton(
                    onClick = { state.cameraHdr = !state.cameraHdr },
                    enabled = !state.cameraIsVideoMode(),
                    modifier = Modifier.semantics { contentDescription = "HDR" },
                ) { HuiSymbol(if (state.cameraHdr) "hdr_on" else "hdr_off", tint = Color.White) }
                IconButton(
                    onClick = { state.showCameraSettings = true },
                    modifier = Modifier.semantics { contentDescription = "Camera options" },
                ) { HuiSymbol("tune", tint = Color.White) }
            }
        }
                if (state.cameraCountdown > 0) {
                    Text(
                        "${state.cameraCountdown}",
                        color = Color.White,
                        fontSize = 120.sp,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                if (state.recording) {
                    Row(
                        Modifier.align(Alignment.TopCenter).padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFE5484D)))
                        Spacer(Modifier.width(8.dp))
                        Text(formatRecordingTime(state.recordingElapsedMillis), color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (state.cameraHdr && !state.cameraIsVideoMode()) {
                    Text(
                        "HDR",
                        Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 56.dp)
                            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                if (state.cameraMode == "Night Sight") {
                    Text(
                        "Night Sight",
                        Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 56.dp)
                            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Box(
                Modifier.fillMaxWidth().height(CameraTokens.BOTTOM_BAR_HEIGHT_DP.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)))),
            ) {
                Column(
                    Modifier.fillMaxSize().padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(.5f, 1f, 2f, 5f).forEach { zoom ->
                FilterChip(
                    state.cameraZoom == zoom,
                    { state.cameraZoom = zoom },
                    label = { Text("${zoom}×") },
                    modifier = Modifier.semantics { contentDescription = "${zoom}×" },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            state.cameraModes.forEach { mode ->
                TextButton(onClick = { state.selectCameraMode(mode) }) {
                    Text(
                        mode,
                        fontWeight = if (state.cameraMode == mode) FontWeight.Bold else FontWeight.Normal,
                        color = if (state.cameraMode == mode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 12.dp),
        ) {
            val latest = state.photos.firstOrNull { !it.trashed }
            Box(
                Modifier.size(CameraTokens.CAPTURE_PREVIEW_DP.dp).clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenApp("photos") }
                    .semantics { contentDescription = "Gallery" },
                contentAlignment = Alignment.Center,
            ) {
                if (latest != null) {
                    PreviewScene(latest.palette, Modifier.fillMaxSize(), latest.zoom, latest.mirrored)
                } else {
                    HuiSymbol("photo_library", size = 32.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // Ring shutter (Google Camera): white ring, filled inner disc;
            // video modes fill red, recording shows a red square.
            Box(
                Modifier.size(CameraTokens.SHUTTER_SIZE_DP.dp).clip(CircleShape)
                    .border(CameraTokens.SHUTTER_RING_STROKE_DP.dp, Color.White, CircleShape)
                    .clickable { state.pressShutter() }
                    .semantics {
                        contentDescription = if (state.cameraCountdown > 0) "Cancel countdown" else "Shutter"
                    },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    state.cameraCountdown > 0 -> Box(
                        Modifier.size(CameraTokens.SHUTTER_INNER_DP.dp).clip(CircleShape).background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) { HuiSymbol("close", size = 28.dp, tint = Color.Black) }
                    state.recording -> Box(
                        Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFE5484D)),
                    )
                    state.cameraIsVideoMode() -> Box(
                        Modifier.size(CameraTokens.SHUTTER_INNER_DP.dp).clip(CircleShape).background(Color(0xFFE5484D)),
                    )
                    else -> Box(
                        Modifier.size(CameraTokens.SHUTTER_INNER_DP.dp).clip(CircleShape).background(Color.White),
                    )
                }
            }
            Box(
                Modifier.size(CameraTokens.SIDE_BUTTON_DP.dp).clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { state.cameraFront = !state.cameraFront }
                    .semantics { contentDescription = "Switch camera" },
                contentAlignment = Alignment.Center,
            ) { HuiSymbol("cameraswitch", size = 24.dp, tint = Color.White) }
        }
                }
            }
        }
    }
}

private fun formatRecordingTime(millis: Long): String {
    val totalSeconds = millis / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}

@Composable
private fun CameraSettingsScreen(state: AppsState) {
    var timerDialog by remember { mutableStateOf(false) }
    var ratioDialog by remember { mutableStateOf(false) }
    var gridDialog by remember { mutableStateOf(false) }
    var flashDialog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { state.showCameraSettings = false },
                modifier = Modifier.semantics { contentDescription = "Back" },
            ) { HuiSymbol("arrow_back") }
            Text("Camera settings", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(16.dp))
        CameraSettingRow("timer", "Countdown timer", when (state.cameraTimerSeconds) {
            0 -> "Off"
            else -> "${state.cameraTimerSeconds} seconds"
        }) { timerDialog = true }
        CameraSettingRow("aspect_ratio", "Aspect ratio", state.cameraRatio) { ratioDialog = true }
        CameraSettingRow("grid_on", "Grid", if (state.cameraGrid) "3×3" else "Off") { gridDialog = true }
        CameraSettingRow("flash_auto", "Flash mode", state.cameraFlashMode) { flashDialog = true }
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HuiSymbol("hdr_on")
            Spacer(Modifier.width(16.dp))
            Text("HDR", Modifier.weight(1f))
            Switch(state.cameraHdr, { state.cameraHdr = it }, modifier = Modifier.semantics { contentDescription = "HDR" })
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HuiSymbol("dark_mode")
            Spacer(Modifier.width(16.dp))
            Text("Night Sight", Modifier.weight(1f))
            Switch(
                state.cameraMode == "Night Sight",
                { enabled -> state.selectCameraMode(if (enabled) "Night Sight" else "Photo") },
                modifier = Modifier.semantics { contentDescription = "Night Sight" },
            )
        }
        Spacer(Modifier.height(24.dp))
    }
    if (timerDialog) {
        CameraChoiceDialog(
            title = "Countdown timer",
            options = listOf(0 to "Off", 3 to "3 seconds", 10 to "10 seconds"),
            selected = state.cameraTimerSeconds,
            onSelect = { state.cameraTimerSeconds = it },
            onDismiss = { timerDialog = false },
        )
    }
    if (ratioDialog) {
        CameraStringChoiceDialog(
            title = "Aspect ratio",
            options = listOf("4:3", "16:9", "1:1", "Full"),
            selected = state.cameraRatio,
            onSelect = { state.cameraRatio = it },
            onDismiss = { ratioDialog = false },
        )
    }
    if (gridDialog) {
        AlertDialog(
            onDismissRequest = { gridDialog = false },
            title = { Text("Grid") },
            text = {
                Column {
                    listOf(false to "Off", true to "3×3").forEach { (value, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { state.cameraGrid = value; gridDialog = false }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(state.cameraGrid == value, { state.cameraGrid = value; gridDialog = false })
                            Text(label, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { gridDialog = false }) { Text("OK") } },
        )
    }
    if (flashDialog) {
        CameraStringChoiceDialog(
            title = "Flash mode",
            options = listOf("Off", "Auto", "On"),
            selected = state.cameraFlashMode,
            onSelect = { state.setFlashMode(it) },
            onDismiss = { flashDialog = false },
        )
    }
}

@Composable
private fun CameraSettingRow(icon: String, label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HuiSymbol(icon)
        Spacer(Modifier.width(16.dp))
        Text(label, Modifier.weight(1f))
        Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        HuiSymbol("chevron_right", size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CameraChoiceDialog(title: String, options: List<Pair<Int, String>>, selected: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(value); onDismiss() }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected == value, { onSelect(value); onDismiss() })
                        Text(label, Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
    )
}

@Composable
private fun CameraStringChoiceDialog(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(option); onDismiss() }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected == option, { onSelect(option); onDismiss() })
                        Text(option, Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
    )
}


@Composable
private fun PreviewScene(palette: Int, modifier: Modifier = Modifier, zoom: Float = 1f, mirrored: Boolean = false, grid: Boolean = false) {
    // Clip to the scene bounds: the hill ovals intentionally extend past the
    // edges, and unclipped drawing bled across grid-tile neighbors.
    Canvas(modifier.clip(RoundedCornerShape(0.dp))) {
        val colors = when (palette % 3) {
            0 -> listOf(Color(0xFF9FBCCB), Color(0xFFF3DAC5), Color(0xFF74908B))
            1 -> listOf(Color(0xFF8DAA8C), Color(0xFFE1DDAC), Color(0xFF587E69))
            else -> listOf(Color(0xFF485B88), Color(0xFFC8B7D1), Color(0xFF334967))
        }
        drawRect(Brush.verticalGradient(colors.take(2)))
        drawCircle(Color(0xFFFFE6B9), size.width * .13f * zoom.coerceAtMost(2f), Offset(size.width * if (mirrored) .3f else .7f, size.height * .28f))
        drawOval(colors[2], Offset(-size.width * .3f, size.height * .55f), androidx.compose.ui.geometry.Size(size.width * 1.7f, size.height))
        drawOval(colors[2].copy(alpha = .8f), Offset(size.width * .15f, size.height * .72f), androidx.compose.ui.geometry.Size(size.width * 1.6f, size.height))
        if (grid) for (third in 1..2) {
            val x = size.width * third / 3
            val y = size.height * third / 3
            drawLine(Color.White.copy(alpha = .55f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            drawLine(Color.White.copy(alpha = .55f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
    }
}

/*
 * Photos ported from pinned AOSP Gallery2 400993d893adcbd6219a659d024c6cfdf412a80b
 * (android17-qpr2-release tip; Gallery2 UI is frozen legacy — Pixel ships
 * Google Photos, parity pending a matching Pixel APK, see FIDELITY):
 * photo_set_item (2dp padding square tiles), album grid (albumset_rows_port=3,
 * album_slot_gap 5dp, thumbnail_margin 3dip), photopage_bottom_controls
 * (bottom action bar, 10dp padding), strings from res/values/strings.xml
 * (delete "Delete", share "Share", details "Details", slideshow "Slideshow",
 * edit "Edit", menu_search "Search", deleted "Deleted"). Favorites/Trash
 * modes follow the modern Photos surfaces (no Gallery2 equivalent strings —
 * functional labels logged in FIDELITY). Artwork is the local procedural
 * PreviewScene model (no MediaStore on the desktop host).
 */
@Composable
private fun PhotosScreen(state: AppsState) {
    val selected = state.photoById(state.selectedPhoto)
    Box(Modifier.fillMaxSize()) {
        if (selected != null) {
            PhotoViewerScreen(state, selected)
        } else {
            PhotoGridScreen(state)
        }
        state.photoMessage?.let { message ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.inverseOnSurface, maxLines = 2)
                    if (state.canUndoPhotoTrash()) {
                        TextButton(onClick = { state.undoTrashPhoto() }) { Text("Undo") }
                    }
                    IconButton(onClick = { state.photoMessage = null }) {
                        HuiSymbol("close", size = 18.dp, tint = MaterialTheme.colorScheme.inverseOnSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoGridScreen(state: AppsState) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var showSearch by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        // Google Photos header (reference): hamburger, title, account. Modes live behind the hamburger.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { showModeMenu = true },
                modifier = Modifier.semantics { contentDescription = "Menu" },
            ) { HuiSymbol("menu") }
            Text("Photos", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            IconButton(
                onClick = { state.photoMode = "Favorites" },
                modifier = Modifier.semantics { contentDescription = "Account" },
            ) { HuiSymbol("account_circle") }
        }
        if (showModeMenu) {
            AlertDialog(
                onDismissRequest = { showModeMenu = false },
                title = { Text("Library") },
                text = {
                    Column {
                        listOf("Photos", "Favorites", "Trash").forEach { mode ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    state.photoMode = mode
                                    state.selectedPhotoIds.clear()
                                    showModeMenu = false
                                }.semantics { contentDescription = mode }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(state.photoMode == mode, {
                                    state.photoMode = mode
                                    state.selectedPhotoIds.clear()
                                    showModeMenu = false
                                })
                                Text(mode, Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showModeMenu = false }) { Text("OK") } },
            )
        }
        if (showSearch || state.photoSearch.isNotEmpty()) OutlinedTextField(
            state.photoSearch, { state.photoSearch = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { contentDescription = "Search" },
            placeholder = { Text("Search photos") },
            singleLine = true,
            leadingIcon = { HuiSymbol("search") },
            trailingIcon = {
                if (state.photoSearch.isNotEmpty()) {
                    IconButton(
                        onClick = { state.photoSearch = "" },
                        modifier = Modifier.semantics { contentDescription = "Clear text" },
                    ) { HuiSymbol("close") }
                }
            },
        )
        if (state.selectedPhotoIds.isNotEmpty()) {
            val inTrash = state.photoMode == "Trash"
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { state.selectedPhotoIds.clear() },
                    modifier = Modifier.semantics { contentDescription = "Close" },
                ) { HuiSymbol("close") }
                Text(state.selectedPhotoIds.size.toString(), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(
                    onClick = {
                        val titles = state.selectedPhotoIds.mapNotNull { state.photoById(it)?.title }
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(titles.joinToString("\n")))
                        state.photoMessage = "Copied ${titles.size} item(s)"
                    },
                    modifier = Modifier.semantics { contentDescription = "Share" },
                ) { HuiSymbol("share") }
                if (inTrash) {
                    IconButton(
                        onClick = {
                            state.selectedPhotoIds.toList().forEach { state.restorePhoto(it) }
                            state.selectedPhotoIds.clear()
                        },
                        modifier = Modifier.semantics { contentDescription = "Restore" },
                    ) { HuiSymbol("restore_from_trash") }
                    IconButton(
                        onClick = {
                            state.selectedPhotoIds.toList().forEach { state.deletePhotoForever(it) }
                        },
                        modifier = Modifier.semantics { contentDescription = "Delete forever" },
                    ) { HuiSymbol("delete") }
                } else {
                    IconButton(
                        onClick = {
                            state.selectedPhotoIds.toList().forEach { state.trashPhoto(it) }
                        },
                        modifier = Modifier.semantics { contentDescription = "Delete" },
                    ) { HuiSymbol("delete") }
                }
            }
        }
        val sections = state.photoSections()
        if (sections.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    when (state.photoMode) {
                        "Favorites" -> "No favorites yet"
                        "Trash" -> "Trash is empty"
                        else -> "No photos"
                    },
                    Modifier.padding(horizontal = 32.dp),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            // Reference grid: 4 columns of ~100dp tiles with 3dp gaps, folder
            // section labels (measured on the seeded API 36 capture at 420dpi).
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                sections.forEach { (label, photosInSection) ->
                    item(key = "section_$label") {
                        Text(
                            label,
                            Modifier.padding(start = 12.dp, top = 12.dp, bottom = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    items(photosInSection.chunked(4), key = { row -> "row_${row.first().id}" }) { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            row.forEach { photo ->
                                PhotoGridCell(state, photo, Modifier.weight(1f))
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        // Google Photos bottom bar (reference): Photos / Search.
        NavigationBar {
            NavigationBarItem(
                selected = !showSearch,
                onClick = { showSearch = false },
                icon = { HuiSymbol("photo_library") },
                label = { Text("Photos", maxLines = 1) },
            )
            NavigationBarItem(
                selected = showSearch,
                onClick = { showSearch = true },
                icon = { HuiSymbol("search") },
                label = { Text("Search", maxLines = 1) },
            )
        }
    }
}

@Composable
private fun PhotoGridCell(state: AppsState, photo: PreviewPhoto, modifier: Modifier = Modifier) {
    val selecting = state.selectedPhotoIds.isNotEmpty()
    val selected = photo.id in state.selectedPhotoIds
    Box(
        modifier.aspectRatio(1f)
            .combinedClickable(
                onClick = {
                    if (selecting) state.togglePhotoSelection(photo.id) else state.selectedPhoto = photo.id
                },
                onLongClick = { state.togglePhotoSelection(photo.id) },
            )
            .semantics { contentDescription = photo.title },
    ) {
        PreviewScene(photo.palette, Modifier.fillMaxSize(), photo.zoom, photo.mirrored)
        if (photo.favorite && !photo.trashed) {
            HuiSymbol(
                "star", size = 16.dp, tint = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
            )
        }
        if (selected) {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                contentAlignment = Alignment.BottomEnd,
            ) {
                HuiSymbol("check_circle", size = 24.dp, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** Labeled viewer bottom-bar action (icon over label, one tap target). */
@Composable
private fun ViewerAction(icon: String, label: String, description: String, onClick: () -> Unit) {
    Column(
        Modifier.clickable(onClick = onClick).semantics { contentDescription = description }.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HuiSymbol(icon, size = 24.dp, tint = Color.White)
        Text(label, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

@Composable
private fun PhotoViewerScreen(state: AppsState, photo: PreviewPhoto) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var showDetails by remember(photo.id) { mutableStateOf(false) }
    var showDeleteDialog by remember(photo.id) { mutableStateOf(false) }
    var moreOpen by remember(photo.id) { mutableStateOf(false) }
    var dragTotal by remember(photo.id) { mutableStateOf(0f) }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // Reference viewer: letterboxed photo on black, swipe left/right to page.
        PreviewScene(
            photo.palette,
            Modifier.fillMaxWidth().aspectRatio(photo.aspectRatio).align(Alignment.Center)
                .pointerInput(photo.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragTotal < -48.dp.toPx()) state.nextPhotoId()?.let { state.selectedPhoto = it }
                            else if (dragTotal > 48.dp.toPx()) state.previousPhotoId()?.let { state.selectedPhoto = it }
                            dragTotal = 0f
                        },
                        onDragCancel = { dragTotal = 0f },
                    ) { change, amount -> change.consume(); dragTotal += amount }
                },
            photo.zoom, photo.mirrored,
        )
        // Top bar: back, cast, favorite, more (reference viewer chrome).
        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { state.selectedPhoto = null },
                modifier = Modifier.semantics { contentDescription = "Navigate up" },
            ) { HuiSymbol("arrow_back", tint = Color.White) }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { state.photoMessage = "Casting is unavailable in this preview" },
                modifier = Modifier.semantics { contentDescription = "Cast. Disconnected" },
            ) { HuiSymbol("cast", tint = Color.White) }
            IconButton(
                onClick = { state.togglePhotoFavorite(photo.id) },
                modifier = Modifier.semantics {
                    contentDescription = if (photo.favorite) "Remove from favorites" else "Favorite"
                },
            ) { HuiSymbol(if (photo.favorite) "star" else "star_border", tint = Color.White) }
            Box {
                IconButton(
                    onClick = { moreOpen = true },
                    modifier = Modifier.semantics { contentDescription = "More options" },
                ) { HuiSymbol("more_vert", tint = Color.White) }
                DropdownMenu(moreOpen, { moreOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Details") },
                        leadingIcon = { HuiSymbol("info") },
                        onClick = { moreOpen = false; showDetails = true },
                    )
                    if (photo.trashed) {
                        DropdownMenuItem(
                            text = { Text("Restore") },
                            leadingIcon = { HuiSymbol("restore_from_trash") },
                            onClick = { moreOpen = false; state.restorePhoto(photo.id) },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete forever") },
                            leadingIcon = { HuiSymbol("delete") },
                            onClick = { moreOpen = false; showDeleteDialog = true },
                        )
                    }
                }
            }
        }
        // Bottom action bar: labeled actions on black (reference viewer).
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Color.Black)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (photo.trashed) {
                ViewerAction("restore_from_trash", "Restore", "Restore") { state.restorePhoto(photo.id) }
                ViewerAction("delete", "Delete forever", "Delete forever") { showDeleteDialog = true }
            } else {
                ViewerAction("share", "Share", "Share") {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(photo.title))
                    state.photoMessage = "Copied ${photo.title}"
                }
                ViewerAction("tune", "Edit", "Edit") {
                    state.photoMessage = "Editing is unavailable in this preview"
                }
                ViewerAction("center_focus_strong", "Lens", "Lens") {
                    state.photoMessage = "Lens is unavailable in this preview"
                }
                ViewerAction("delete", "Delete", "Delete") { showDeleteDialog = true }
            }
        }
    }
    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text("Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PhotoInfoRow("Name", photo.title)
                    if (photo.createdMillis > 0L) PhotoInfoRow("Date", state.formatPhotoDate(photo.createdMillis))
                    PhotoInfoRow("Size", state.formatFileSize(photo.sizeBytes))
                    if (photo.location.isNotBlank()) PhotoInfoRow("Location", photo.location)
                    PhotoInfoRow("Favorite", if (photo.favorite) "Yes" else "No")
                }
            },
            confirmButton = { TextButton(onClick = { showDetails = false }) { Text("OK") } },
        )
    }
    if (showDeleteDialog) {
        if (photo.trashed) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                text = { Text("Delete this photo forever?") },
                confirmButton = {
                    TextButton(onClick = { showDeleteDialog = false; state.deletePhotoForever(photo.id) }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } },
            )
        } else {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                text = { Text("Move this photo to trash?") },
                confirmButton = {
                    TextButton(onClick = { showDeleteDialog = false; state.trashPhoto(photo.id) }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun PhotoInfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.width(90.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}


/*
 * Contacts ported from pinned AOSP Contacts 820a8a55030a17a540920e6f2b00a61cf6c8dfcd
 * (android17-qpr2-release): people_activity (list + FAB), contact_list_content
 * (PinnedHeaderListView: section headers + fast scroll), quickcontact_activity/
 * _content/_header (detail cards), contact_editor_fragment (editor).
 * Dimens from res/values/dimens.xml (list item 56dp, header 48dp, photo 40dp,
 * gap 15dp, FAB 56dp/16dp margins/88dp list bottom padding, editor line 54dp,
 * quickcontact title max 32sp, chip item 72dp); strings verbatim from
 * res/values/strings.xml (searchHint, description_clear_search, noContacts,
 * listFoundAllContactsZero, menu_editContact/menu_deleteContact/menu_share,
 * menu_addStar/menu_removeStar, call_mobile etc., video_chat, email,
 * phoneLabelsGroup, label_notes, deleteConfirmation(+_positive_button),
 * undo, contact_editor_title_new_contact/_existing_contact, menu_save,
 * cancel_confirmation_dialog_*, contactSavedNamedToast shape,
 * contacts_deleted_one_named_toast shape, editor_account_selector_title,
 * account_phone "Device", action_menu_add_new_contact_button,
 * description_action_menu_add_star/remove_star).
 */
@Composable
private fun ContactsScreen(state: AppsState, onOpenApp: (String) -> Unit) {
    if (state.showContactEditor) {
        ContactEditorScreen(state)
        ContactDiscardDialog(state)
        return
    }
    Column(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
        val selected = state.contactById(state.selectedContact)
        if (selected != null) {
            ContactDetailScreen(state, selected, onOpenApp)
        } else if (state.contactTab == "Organize") {
            ContactOrganizeScreen(state)
        } else {
            ContactListScreen(state)
            // people_activity FAB: 56dp, bottom-end, 16dp margins.
            FloatingActionButton(
                onClick = { state.openContactEditor(null) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).size(56.dp)
                    .semantics { contentDescription = "Create new contact" },
            ) { HuiSymbol("add", size = 24.dp) }
        }
        state.contactMessage?.let { message ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 88.dp, bottom = 16.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.inverseOnSurface, maxLines = 2)
                    if (state.canUndoContactDelete()) {
                        TextButton(onClick = { state.undoDeleteContact() }) { Text("Undo") }
                    }
                    IconButton(onClick = { state.contactMessage = null }) {
                        HuiSymbol("close", size = 18.dp, tint = MaterialTheme.colorScheme.inverseOnSurface)
                    }
                }
            }
        }
    }
    // Google Contacts bottom navigation (reference capture): Contacts / Organize.
    // Shown only on the list shell (detail/editor are full-screen tasks).
    if (state.contactById(state.selectedContact) == null) {
        NavigationBar {
            listOf(
                Triple("Contacts", "person", "Contacts"),
                Triple("Organize", "bookmark", "Organize"),
            ).forEach { (tab, icon, label) ->
                NavigationBarItem(
                    selected = state.contactTab == tab,
                    onClick = { state.contactTab = tab },
                    icon = { HuiSymbol(icon) },
                    label = { Text(label, maxLines = 1) },
                )
            }
        }
    }
    }
}

@Composable
private fun ContactOrganizeScreen(state: AppsState) {
    val favorites = state.contacts.filter { it.favorite }.sortedBy { it.name.lowercase() }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("Organize", Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.headlineSmall)
        Text(
            if (favorites.isEmpty()) "No favorites yet" else "Favorites · ${favorites.size}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(favorites, key = { "org_${it.id}" }) { contact ->
                Row(
                    Modifier.fillMaxWidth().height(56.dp).clickable {
                        state.contactTab = "Contacts"
                        state.selectedContact = contact.id
                    }.semantics { contentDescription = contact.name }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AvatarInitials(contact.name, 40.dp)
                    Spacer(Modifier.width(15.dp))
                    Column(Modifier.weight(1f)) {
                        Text(contact.name, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(contact.number, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HuiSymbol("star", size = 18.dp, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun ContactDiscardDialog(state: AppsState) {
    if (!state.showContactDiscard) return
    AlertDialog(
        onDismissRequest = { state.showContactDiscard = false },
        text = { Text("Discard changes?") },
        confirmButton = { TextButton(onClick = { state.closeContactEditor() }) { Text("Discard") } },
        dismissButton = { TextButton(onClick = { state.showContactDiscard = false }) { Text("Cancel") } },
    )
}

@Composable
private fun ContactListScreen(state: AppsState) {
    val sections = state.contactSections()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Flattened item indices of each section header (for the fast-scroll rail).
    val headerIndices = remember(sections) {
        val map = mutableMapOf<Char, Int>()
        var index = 0
        for ((letter, contacts) in sections) {
            map[letter] = index
            index += 1 + contacts.size
        }
        map
    }
    var filterMenuOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        // Google Contacts search pill (reference capture): rounded, filled, account avatar at end.
        OutlinedTextField(
            state.contactQuery, { state.contactQuery = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { contentDescription = "Search contacts" },
            placeholder = { Text("Search contacts") },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
            ),
            leadingIcon = { HuiSymbol("search") },
            trailingIcon = {
                if (state.contactQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { state.contactQuery = "" },
                        modifier = Modifier.semantics { contentDescription = "Clear search" },
                    ) { HuiSymbol("close") }
                } else {
                    Box(
                        Modifier.padding(end = 8.dp).size(36.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) { HuiSymbol("person", size = 22.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            },
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                Row(
                    Modifier.clickable { filterMenuOpen = true }
                        .semantics { contentDescription = state.contactFilter }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HuiSymbol("group", size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text(state.contactFilter, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.width(4.dp))
                    HuiSymbol("expand_more", size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(filterMenuOpen, { filterMenuOpen = false }) {
                    listOf("All contacts", "Favorites").forEach { filter ->
                        DropdownMenuItem(
                            text = { Text(filter) },
                            onClick = { state.contactFilter = filter; filterMenuOpen = false },
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { state.contactSortDesc = !state.contactSortDesc },
                modifier = Modifier.semantics { contentDescription = "Sort by" },
            ) { HuiSymbol("tune") }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                // floating_action_button_list_bottom_padding = 88dp.
                contentPadding = PaddingValues(bottom = 88.dp),
            ) {
                if (state.contacts.isEmpty()) {
                    item(key = "emptyAll") {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 96.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            HuiSymbol("person_off", size = 96.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(24.dp))
                            Text(
                                "No contacts yet",
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else if (sections.isEmpty()) {
                    item(key = "emptySearch") {
                        Text(
                            "No contacts",
                            Modifier.fillMaxWidth().padding(32.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                sections.forEach { (letter, contacts) ->
                    item(key = "header_$letter") {
                        // Pixel section header: 32dp row, 12sp letter in onSurface
                        // (ContactsTokens; AOSP 48dp header superseded on this surface).
                        Box(
                            Modifier.fillMaxWidth().height(ContactsTokens.SECTION_HEADER_HEIGHT_DP.dp)
                                .padding(start = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                letter.toString(),
                                fontSize = ContactsTokens.SECTION_LETTER_FONT_SP.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    items(contacts, key = { it.id }) { contact ->
                        ContactRow(contact) { state.selectedContact = contact.id }
                    }
                }
            }
            if (state.contactQuery.isBlank() && sections.sumOf { it.second.size } > 10) {
                Column(
                    Modifier.align(Alignment.CenterEnd).padding(end = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    sections.forEach { (letter, _) ->
                        Text(
                            letter.toString(),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 1.dp)
                                .clickable {
                                    headerIndices[letter]?.let { target ->
                                        scope.launch { listState.animateScrollToItem(target) }
                                    }
                                }
                                .semantics { contentDescription = "Scroll to $letter" }
                                .padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(contact: Contact, click: () -> Unit) {
    // contact_browser_list_item_height 56dp, photo 40dp, gap 15dp, text 16sp.
    Row(
        Modifier.fillMaxWidth().height(56.dp).clickable(onClick = click)
            .semantics { contentDescription = contact.name }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Reference avatars: teal fill, large white initial (ContactsTokens).
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(ContactsTokens.AVATAR_COLOR),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                contact.name.trim().take(1).uppercase(),
                color = Color.White,
                fontSize = ContactsTokens.AVATAR_INITIAL_FONT_SP.sp,
                lineHeight = ContactsTokens.AVATAR_INITIAL_FONT_SP.sp,
            )
        }
        Spacer(Modifier.width(15.dp))
        // Reference list rows are name-only (no number subtitle, no favorite star).
        Text(contact.name, Modifier.weight(1f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ContactDetailScreen(state: AppsState, contact: Contact, onOpenApp: (String) -> Unit) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var showDelete by remember(contact.id) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        // Google Contacts detail chrome: back / edit / favorite in the top bar,
        // huge centered teal avatar, three circular actions, one info card.
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { state.selectedContact = null },
                modifier = Modifier.semantics { contentDescription = "Back" },
            ) { HuiSymbol("arrow_back") }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { state.openContactEditor(contact.id) },
                modifier = Modifier.semantics { contentDescription = "Edit" },
            ) { HuiSymbol("edit") }
            IconButton(
                onClick = { state.toggleFavorite(contact.id) },
                modifier = Modifier.semantics {
                    contentDescription = if (contact.favorite) "Remove from favorites" else "Add to favorites"
                },
            ) { HuiSymbol(if (contact.favorite) "star" else "star_border", tint = MaterialTheme.colorScheme.primary) }
        }
        Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(ContactsTokens.DETAIL_AVATAR_DP.dp).clip(CircleShape)
                    .background(ContactsTokens.AVATAR_COLOR),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    contact.name.trim().take(1).uppercase(),
                    color = Color.White,
                    fontSize = ContactsTokens.DETAIL_INITIAL_FONT_SP.sp,
                    lineHeight = ContactsTokens.DETAIL_INITIAL_FONT_SP.sp,
                )
            }
            Spacer(Modifier.height(16.dp))
            // quickcontact_maximum_title_size = 32sp.
            Text(contact.name, fontSize = 32.sp, lineHeight = 36.sp, textAlign = TextAlign.Center)
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ContactAction("call", "Call", "Call ${contact.phoneType.lowercase()}") {
                if (state.placeCall(contact.number)) onOpenApp("phone")
            }
            ContactAction("message", "Message", "Send message") {
                if (state.composeTo(contact.number)) onOpenApp("messages")
            }
            // Reference third action is "Set up" (video-call setup); the host
            // places a voice preview call (no video flag in PreviewCall).
            ContactAction("videocam", "Set up", "Video chat") {
                if (state.placeCall(contact.number)) onOpenApp("phone")
            }
        }
        ContactCard("Contact info") {
            Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                HuiSymbol("call", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(state.formatDialedNumber(contact.number), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(contact.phoneType, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(
                    onClick = { if (state.composeTo(contact.number)) onOpenApp("messages") },
                    modifier = Modifier.semantics { contentDescription = "Send message" },
                ) { HuiSymbol("message") }
            }
            if (contact.email.isNotBlank()) {
                Row(
                    Modifier.fillMaxWidth().height(72.dp).clickable {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(contact.email))
                        state.contactMessage = "Email copied"
                    }.semantics { contentDescription = "Email" }.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HuiSymbol("mail", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(contact.email, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Email", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (contact.address.isNotBlank()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    HuiSymbol("location_on", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(16.dp))
                    Text(contact.address, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (contact.notes.isNotBlank()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    HuiSymbol("sticky_note_2", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(16.dp))
                    Text(contact.notes, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        // Contact settings section (reference rows below the info card;
        // ringtone/home-screen/voicemail rows omitted — no host services).
        Text("Contact settings", Modifier.padding(start = 8.dp, top = 24.dp), style = MaterialTheme.typography.titleMedium)
        Row(
            Modifier.fillMaxWidth().height(56.dp)
                .clickable {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(state.shareContactText(contact)))
                    state.contactMessage = "Contact details copied"
                }
                .semantics { contentDescription = "Share" }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HuiSymbol("share", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Text("Share contact", style = MaterialTheme.typography.bodyLarge)
        }
        Row(
            Modifier.fillMaxWidth().height(56.dp)
                .clickable { showDelete = true }
                .semantics { contentDescription = "Delete" }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HuiSymbol("delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Text("Delete", style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(32.dp))
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            text = { Text("Delete this contact?") },
            confirmButton = {
                TextButton(onClick = { showDelete = false; state.deleteContact(contact.id) }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ContactAction(icon: String, label: String, description: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.size(56.dp).semantics { contentDescription = description },
        ) { HuiSymbol(icon) }
        Text(label, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ContactCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    ) {
        Column {
            // expanding_entry_card_title_text_size 16sp, title padding 16dp.
            Text(title, Modifier.padding(horizontal = 20.dp, vertical = 13.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            content()
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ContactEditorScreen(state: AppsState) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    if (state.contactEditorDirty()) state.showContactDiscard = true else state.closeContactEditor()
                },
                modifier = Modifier.semantics { contentDescription = "Cancel" },
            ) { HuiSymbol("close") }
            Text(
                if (state.editingContactId == null) "Create new contact" else "Edit contact",
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Saving to", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(8.dp))
            Text("Device", style = MaterialTheme.typography.bodyMedium)
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Host has no photo picker; initials avatar stands in (see FIDELITY).
            AvatarInitials(state.contactEditorName.ifBlank { "?" }, 96.dp)
        }
        // Editor lines: editor_min_line_item_height 54dp, form text 16sp.
        OutlinedTextField(
            state.contactEditorName, { state.contactEditorName = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            label = { Text("Name") }, singleLine = true,
            isError = state.contactEditorError != null,
        )
        OutlinedTextField(
            state.contactEditorNumber, { state.contactEditorNumber = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            label = { Text("Phone") }, singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone,
            ),
            isError = state.contactEditorError != null,
        )
        Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Mobile", "Home", "Work", "Other").forEach { type ->
                FilterChip(
                    state.contactEditorPhoneType == type,
                    { state.contactEditorPhoneType = type },
                    label = { Text(type) },
                )
            }
        }
        OutlinedTextField(
            state.contactEditorEmail, { state.contactEditorEmail = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            label = { Text("Email") }, singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Email,
            ),
        )
        OutlinedTextField(
            state.contactEditorAddress, { state.contactEditorAddress = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            label = { Text("Address") },
        )
        OutlinedTextField(
            state.contactEditorNotes, { state.contactEditorNotes = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            label = { Text("Notes") }, minLines = 2,
        )
        state.contactEditorError?.let { error ->
            Text(error, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = { state.saveContactFromEditor() },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp)
                .semantics { contentDescription = "Save" },
        ) { Text("Save") }
    }
}

/*
 * Files ported from pinned AOSP DocumentsUI 0c5d8d6f455829495f15827c264ca0b2e19142f0
 * (android17-qpr2-release tip). NOTE: AOSP DocumentsUI is the baseline; Pixel
 * ships the proprietary Google Files app — parity pending a matching Pixel APK
 * (see FIDELITY). Structure/strings/dimens from res/layout/{item_doc_list,
 * item_doc_grid, item_root, fragment_directory, dialog_sorting}.xml,
 * res/values/dimens.xml (list item 72dp, icon frame 72x72dp, thumbnail 40dp,
 * grid width 152dp, item margin 6dp, root min height 52dp, root icon 24dp)
 * and res/values/strings.xml (roots: root_recent "Recent", images_shortcut_label,
 * downloads_label, root_trash; search_bar_generic_hint "Search",
 * search_bar_clear "Clear text"; menu_grid/menu_list/menu_search/menu_sort
 * "Sort by..."/menu_create_dir "New folder"/menu_show_hidden_files/
 * menu_hide_hidden_files/menu_select_all/menu_share/menu_delete/
 * menu_move_to_trash/menu_restore_from_trash/menu_permanently_delete/
 * menu_rename/menu_inspect "Get info"/menu_open; sort_dimension_* labels;
 * empty "No items"; root_info_header_* titles; empty_trash_* dialog/banner).
 */
@Composable
private fun FilesScreen(state: AppsState) {
    val detail = state.fileById(state.selectedFile)
    Box(Modifier.fillMaxSize()) {
        if (detail != null) {
            FileDetailScreen(state, detail)
        } else {
            FileBrowseScreen(state)
        }
        state.filesMessage?.let { message ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.inverseOnSurface, maxLines = 2)
                    IconButton(onClick = { state.filesMessage = null }) {
                        HuiSymbol("close", size = 18.dp, tint = MaterialTheme.colorScheme.inverseOnSurface)
                    }
                }
            }
        }
    }
}

private fun fileIcon(entry: FileEntry): String = when {
    entry.isFolder -> "folder"
    entry.mimeType.startsWith("image") -> "image"
    entry.mimeType.startsWith("audio") -> "music_note"
    entry.mimeType.startsWith("video") -> "movie"
    entry.mimeType == "application/pdf" -> "picture_as_pdf"
    else -> "insert_drive_file"
}

private fun fileTypeLabel(entry: FileEntry): String = when {
    entry.isFolder -> "Folder"
    entry.mimeType.startsWith("image") -> "Image"
    entry.mimeType.startsWith("audio") -> "Audio"
    entry.mimeType.startsWith("video") -> "Video"
    entry.mimeType == "application/pdf" -> "PDF document"
    entry.mimeType == "text/plain" -> "Text document"
    else -> entry.mimeType
}

@Composable
private fun FileBrowseScreen(state: AppsState) {
    var showSort by remember { mutableStateOf(false) }
    var showNewFolder by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showSearchField by remember { mutableStateOf(false) }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                state.fileRoots.forEach { root ->
                    NavigationDrawerItem(
                        label = { Text(root.label, maxLines = 1) },
                        icon = { HuiSymbol(root.icon) },
                        selected = state.currentFileFolderId == root.id && state.fileSearch.isBlank(),
                        onClick = {
                            state.openFileFolder(root.id)
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            .semantics { contentDescription = root.label },
                    )
                }
            }
        },
    ) {
    Column(Modifier.fillMaxSize()) {
        // Google Files / DocumentsUI app bar: drawer, title, search, overflow.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { scope.launch { drawerState.open() } },
                modifier = Modifier.semantics { contentDescription = "Open navigation drawer" },
            ) { HuiSymbol("menu") }
            Text(
                when {
                    state.fileSearch.isNotBlank() -> "Search results"
                    state.currentFileFolderId == "recent" -> "Files"
                    else -> state.fileRootById(state.currentFileFolderId)?.label
                        ?: state.fileById(state.currentFileFolderId)?.name ?: "Files"
                },
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = {
                    showSearchField = !showSearchField
                    if (!showSearchField) state.fileSearch = ""
                },
                modifier = Modifier.semantics { contentDescription = "Search" },
            ) { HuiSymbol("search") }
            Box {
                IconButton(
                    onClick = { overflowOpen = true },
                    modifier = Modifier.semantics { contentDescription = "More options" },
                ) { HuiSymbol("more_vert") }
                DropdownMenu(overflowOpen, { overflowOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("New folder") },
                        leadingIcon = { HuiSymbol("create_new_folder") },
                        onClick = { overflowOpen = false; showNewFolder = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Sort by...") },
                        leadingIcon = { HuiSymbol("sort") },
                        onClick = { overflowOpen = false; showSort = true },
                        modifier = Modifier.semantics { contentDescription = "Sort by" },
                    )
                    DropdownMenuItem(
                        text = { Text("Select all") },
                        leadingIcon = { HuiSymbol("check") },
                        onClick = { state.selectAllInCurrentFolder(); overflowOpen = false },
                    )
                    DropdownMenuItem(
                        text = { Text(if (state.showHiddenFiles) "Don't show hidden files" else "Show hidden files") },
                        leadingIcon = { HuiSymbol("visibility") },
                        onClick = { state.showHiddenFiles = !state.showHiddenFiles; overflowOpen = false },
                    )
                }
            }
        }
        if (showSearchField || state.fileSearch.isNotEmpty()) {
            OutlinedTextField(
                state.fileSearch, { state.fileSearch = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { contentDescription = "Search" },
                placeholder = { Text("Search") },
                singleLine = true,
                leadingIcon = { HuiSymbol("search") },
                trailingIcon = {
                    if (state.fileSearch.isNotEmpty()) {
                        IconButton(
                            onClick = { state.fileSearch = "" },
                            modifier = Modifier.semantics { contentDescription = "Clear text" },
                        ) { HuiSymbol("close") }
                    }
                },
            )
        }
        // Folder breadcrumb (primary), as in the reference Downloads view.
        if (state.currentFileFolderId != "recent" && state.fileSearch.isBlank()) {
            state.fileRootById(state.currentFileFolderId)?.let { root ->
                Text(
                    root.label,
                    Modifier.padding(start = 16.dp, top = 2.dp, bottom = 4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
            }
        }
        // Roots row (sidebar roots rendered as a chip row in this port).
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.fileRoots.forEach { root ->
                val selected = state.currentFileFolderId == root.id && state.fileSearch.isBlank()
                FilterChip(
                    selected,
                    {
                        state.openFileFolder(root.id)
                    },
                    leadingIcon = {
                        HuiSymbol(
                            root.icon, size = 18.dp,
                            tint = FilesTokens.chipIconColor(root.id) ?: Color.Unspecified,
                        )
                    },
                    label = { Text(root.label) },
                    modifier = Modifier.semantics { contentDescription = root.label },
                )
            }
        }
        if (state.selectedFileIds.isNotEmpty()) {
            FileSelectionBar(state)
        } else {
            // Section label + view toggle (sort lives in the header overflow).
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (state.fileSearch.isNotBlank()) "Search results" else state.currentFileTitle(),
                    Modifier.weight(1f).padding(start = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = { state.fileGridView = !state.fileGridView },
                    modifier = Modifier.semantics {
                        contentDescription = if (state.fileGridView) "List view" else "Grid view"
                    },
                ) { HuiSymbol(if (state.fileGridView) "view_list" else "grid_view") }
            }
        }
        if (state.currentFileFolderId == "trash" && state.fileSearch.isBlank()) {
            TrashBanner(state)
        }
        // Recent is chronological (DocumentsUI recent root); other locations honor the sort setting.
        val entries = if (state.currentFileFolderId == "recent" && state.fileSearch.isBlank()) {
            state.filesInCurrentFolder()
        } else {
            state.sortedFiles(state.filesInCurrentFolder())
        }
        if (entries.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "No items",
                    Modifier.padding(horizontal = 32.dp),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (state.fileGridView) {
            LazyVerticalGrid(
                columns = GridCells.FixedSize(152.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(entries, key = { "grid_${it.id}" }) { entry ->
                    FileGridItem(state, entry)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                items(entries, key = { "list_${it.id}" }) { entry ->
                    FileListRow(state, entry)
                }
            }
        }
    }
    }
    if (showSort) {
        AlertDialog(
            onDismissRequest = { showSort = false },
            title = { Text("Sort by") },
            text = {
                Column {
                    FileSort.entries.forEach { sort ->
                        Row(
                            Modifier.fillMaxWidth().clickable { state.fileSort = sort; showSort = false }
                                .semantics { contentDescription = sort.label }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(state.fileSort == sort, { state.fileSort = sort; showSort = false })
                            Text(sort.label, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSort = false }) { Text("OK") } },
        )
    }
    if (showNewFolder) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text("New folder") },
            text = {
                OutlinedTextField(
                    name, { name = it }, singleLine = true, label = { Text("Folder name") },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Folder name" },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = { if (state.createFolder(name)) showNewFolder = false },
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun TrashBanner(state: AppsState) {
    var showEmptyDialog by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Items in the trash for more than 30 days will be automatically deleted",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = { showEmptyDialog = true }) { Text("Empty trash") }
        }
    }
    if (showEmptyDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyDialog = false },
            title = { Text("Empty trash?") },
            text = { Text("All items in trash will be deleted forever. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { showEmptyDialog = false; state.emptyTrash() }) { Text("Delete forever") }
            },
            dismissButton = { TextButton(onClick = { showEmptyDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun FileSelectionBar(state: AppsState) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val inTrash = state.currentFileFolderId == "trash"
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { state.clearFileSelection() },
            modifier = Modifier.semantics { contentDescription = "Close" },
        ) { HuiSymbol("close") }
        Text(
            state.selectedFileIds.size.toString(),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
        )
        IconButton(
            onClick = {
                val names = state.selectedFileIds.mapNotNull { state.fileById(it)?.name }
                clipboard.setText(androidx.compose.ui.text.AnnotatedString(names.joinToString("\n")))
                state.filesMessage = "Copied ${names.size} item(s)"
            },
            modifier = Modifier.semantics { contentDescription = "Share" },
        ) { HuiSymbol("share") }
        if (inTrash) {
            IconButton(
                onClick = { state.restoreTrashedFiles() },
                modifier = Modifier.semantics { contentDescription = "Restore" },
            ) { HuiSymbol("restore_from_trash") }
            IconButton(
                onClick = { state.deleteSelectedFilesForever() },
                modifier = Modifier.semantics { contentDescription = "Delete forever" },
            ) { HuiSymbol("delete") }
        } else if (state.canTrashSelection()) {
            IconButton(
                onClick = { state.trashSelectedFiles() },
                modifier = Modifier.semantics { contentDescription = "Move to trash" },
            ) { HuiSymbol("delete") }
        }
    }
}

private fun fileSummary(state: AppsState, entry: FileEntry): String =
    if (entry.isFolder) {
        val count = state.files.count { it.folderId == entry.id && !it.trashed }
        if (count == 1) "1 item" else "$count items"
    } else {
        "${state.formatFileDate(entry.modifiedMillis)} • ${state.formatFileSize(entry.sizeBytes)}"
    }

@Composable
private fun FileListRow(state: AppsState, entry: FileEntry) {
    val selecting = state.selectedFileIds.isNotEmpty()
    val selected = entry.id in state.selectedFileIds
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).combinedClickable(
            onClick = {
                when {
                    selecting -> state.toggleFileSelection(entry.id)
                    entry.isFolder -> state.openFileFolder(entry.id)
                    else -> state.selectedFile = entry.id
                }
            },
            onLongClick = { state.toggleFileSelection(entry.id) },
        ).semantics { contentDescription = entry.name }
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // list_item_width/height 72dp icon frame, thumbnail 40dp.
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            val photo = entry.photoId?.let { photoId -> state.photos.firstOrNull { it.id == photoId } }
            if (photo != null && !entry.isFolder) {
                PreviewScene(photo.palette, Modifier.size(56.dp).clip(RoundedCornerShape(4.dp)))
            } else {
                HuiSymbol(fileIcon(entry), size = 40.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(entry.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
            Text(
                fileSummary(state, entry),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (entry.starred) {
            HuiSymbol("star", size = 18.dp, tint = MaterialTheme.colorScheme.primary)
        }
        if (selecting) {
            Spacer(Modifier.width(8.dp))
            Checkbox(selected, { state.toggleFileSelection(entry.id) })
        }
    }
}

@Composable
private fun FileGridItem(state: AppsState, entry: FileEntry) {
    val selecting = state.selectedFileIds.isNotEmpty()
    val selected = entry.id in state.selectedFileIds
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.clickable {
            when {
                selecting -> state.toggleFileSelection(entry.id)
                entry.isFolder -> state.openFileFolder(entry.id)
                else -> state.selectedFile = entry.id
            }
        }.semantics { contentDescription = entry.name },
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
                val photo = entry.photoId?.let { photoId -> state.photos.firstOrNull { it.id == photoId } }
                if (photo != null && !entry.isFolder) {
                    PreviewScene(photo.palette, Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)))
                } else {
                    HuiSymbol(fileIcon(entry), size = 48.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) {
                    HuiSymbol(
                        "check_circle", size = 24.dp,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
            }
            Text(
                entry.name,
                Modifier.padding(top = 6.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FileDetailScreen(state: AppsState, entry: FileEntry) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var showRename by remember(entry.id) { mutableStateOf(false) }
    var showDeleteDialog by remember(entry.id) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val photo = entry.photoId?.let { photoId -> state.photos.firstOrNull { it.id == photoId } }
        if (photo != null && !entry.isFolder) {
            PreviewScene(photo.palette, Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(16.dp)))
        } else {
            HuiSymbol(fileIcon(entry), size = 96.dp, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text(entry.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!entry.isFolder) {
                Button(onClick = { state.filesMessage = "Opening ${entry.name}" }) { Text("Open") }
            } else {
                Button(onClick = { state.openFileFolder(entry.id) }) { Text("Open") }
            }
            FilledTonalButton(onClick = {
                clipboard.setText(androidx.compose.ui.text.AnnotatedString(entry.name))
                state.filesMessage = "Copied ${entry.name}"
            }) { Text("Share") }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = { state.toggleFileStar(entry.id) },
                modifier = Modifier.semantics {
                    contentDescription = if (entry.starred) "Remove star" else "Star"
                },
            ) { HuiSymbol(if (entry.starred) "star" else "star_border", tint = MaterialTheme.colorScheme.primary) }
            TextButton(onClick = { showRename = true }) {
                HuiSymbol("edit", size = 18.dp); Spacer(Modifier.width(4.dp)); Text("Rename")
            }
            if (entry.trashed) {
                TextButton(onClick = { state.restoreTrashedFiles(); state.selectedFile = entry.id }) {
                    HuiSymbol("restore_from_trash", size = 18.dp); Spacer(Modifier.width(4.dp)); Text("Restore")
                }
            } else {
                TextButton(onClick = { showDeleteDialog = true }) {
                    HuiSymbol("delete", size = 18.dp); Spacer(Modifier.width(4.dp)); Text("Delete")
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FileInfoRow("Type", fileTypeLabel(entry))
            if (!entry.isFolder) FileInfoRow("Size", state.formatFileSize(entry.sizeBytes))
            FileInfoRow("Modified", state.formatFileDate(entry.modifiedMillis))
            FileInfoRow("Location", state.fileRootById(entry.folderId)?.label ?: state.fileById(entry.folderId)?.name ?: entry.folderId)
            if (entry.mimeType.isNotBlank() && !entry.isFolder) FileInfoRow("MIME type", entry.mimeType)
        }
        if (!entry.isFolder && entry.mimeType == "text/plain") {
            Text(
                "Meeting notes, errands and half-finished drafts live here.\n\n- call the dentist\n- renew library books\n- sketch the hallway shelf",
                Modifier.fillMaxWidth().padding(top = 24.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
    if (showRename) {
        var name by remember(entry.id) { mutableStateOf(entry.name) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    name, { name = it }, singleLine = true, label = { Text("File name") },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "File name" },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = { if (state.renameFile(entry.id, name)) showRename = false },
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } },
        )
    }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Move to trash?") },
            text = { Text("${entry.name} will be moved to trash.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    state.toggleFileSelection(entry.id)
                    state.trashSelectedFiles()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun FileInfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.width(120.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}


@Composable
private fun CalendarScreen() {
    Column(Modifier.padding(24.dp)) {
        Text("December 2026", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        Row { listOf("M", "T", "W", "T", "F", "S", "S").forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center) } }
        repeat(5) { row -> Row(Modifier.fillMaxWidth()) { repeat(7) { col ->
            val day = row * 7 + col
            Box(Modifier.weight(1f).height(48.dp).padding(4.dp).background(if (day == 14) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, CircleShape), contentAlignment = Alignment.Center) {
                if (day in 1..31) Text("$day")
            }
        } } }
        Text("Today · Design review", Modifier.padding(top = 24.dp), style = MaterialTheme.typography.titleMedium)
        Text("10:00–10:30", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun LocalInformation(title: String, body: String, symbol: String) {
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        HuiSymbol(symbol, size = 80.dp, tint = MaterialTheme.colorScheme.primary)
        Text(title, Modifier.padding(vertical = 24.dp), style = MaterialTheme.typography.headlineMedium)
        Text(body, textAlign = TextAlign.Center)
    }
}
