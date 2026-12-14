package com.hui.apps

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.clip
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
import com.hui.tokens.type.HuiSymbol
import java.util.Locale

@Composable
fun AppsScreen(id: String, state: AppsState, onBack: () -> Unit, onOpenApp: (String) -> Unit, embedded: Boolean = false) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(top = if (embedded) 0.dp else 40.dp, bottom = if (embedded) 0.dp else 36.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (!state.back(id)) onBack() }) { HuiSymbol("arrow_back") }
                Text(id.replaceFirstChar { it.uppercase() }, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (id == "calculator") IconButton(onClick = { state.calculator.showHistory = !state.calculator.showHistory }) { HuiSymbol("history") }
                if (id == "messages") IconButton(onClick = { state.composing = true; state.conversationId = null }) { HuiSymbol("edit_square") }
            }
            Box(Modifier.weight(1f)) {
                when (id) {
                    "calculator" -> CalculatorScreen(state.calculator)
                    "phone" -> PhoneScreen(state)
                    "messages" -> MessagesScreen(state)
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
            items(state.history.toList()) { (expression, result) -> Surface(Modifier.fillMaxWidth().clickable { state.expression = expression; state.showHistory = false }, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.padding(20.dp)) { Text(expression); Text("= $result", style = MaterialTheme.typography.titleLarge) }
            } }
            item { TextButton(onClick = { state.history.clear() }) { Text("Clear history") } }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val compact = maxHeight < 420.dp
    val scrollKeys = maxHeight < 600.dp || LocalDensity.current.fontScale >= 1.5f
    Column(Modifier.fillMaxSize().then(if (scrollKeys) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(horizontal = 16.dp)) {
        val displayModifier = if (scrollKeys) Modifier.heightIn(min = if (compact) 60.dp else 120.dp)
            else Modifier.weight(1f).verticalScroll(rememberScrollState())
        Column(displayModifier.fillMaxWidth(), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Bottom) {
            Text(state.expression.ifEmpty { "0" }, fontSize = 38.sp, lineHeight = 48.sp, textAlign = TextAlign.End)
            Text(state.error ?: state.result, color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 12.dp, bottom = 20.dp))
        }
        TextButton(onClick = { state.scientific = !state.scientific }, modifier = Modifier.align(Alignment.Start)) { Text(if (state.scientific) "Basic" else "Scientific · radians") }
        if (state.scientific) {
            listOf(listOf("sin(", "cos(", "tan(", "π"), listOf("ln(", "log(", "sqrt(", "^"), listOf("(", ")", "!", "e")).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key -> FilledTonalButton(onClick = { state.press(key) }, modifier = Modifier.weight(1f).height(40.dp), contentPadding = PaddingValues(0.dp)) { Text(key) } }
                }
            }
        }
        listOf(listOf("AC", "⌫", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("()", "0", ".", "=")).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val operator = key in listOf("÷", "×", "−", "+", "=", "AC")
                    Button(onClick = { state.press(if (key == "()") if (state.expression.count { it == '(' } > state.expression.count { it == ')' }) ")" else "(" else key) }, modifier = Modifier.weight(1f).height(if (compact) 44.dp else 64.dp).semantics { contentDescription = "Calculator $key" },
                        shape = RoundedCornerShape(if (key == "=") 20.dp else 32.dp), contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (key == "=") MaterialTheme.colorScheme.primary else if (operator) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (key == "=") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)) { Text(key, fontSize = 24.sp) }
                }
            }
        }
    }
    }
}

@Composable
private fun PhoneScreen(state: AppsState) {
    val active = state.call
    if (active != null) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            Text("Preview call · no network call", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            HuiSymbol("account_circle", size = 100.dp)
            Text(state.callerName(active.number), style = MaterialTheme.typography.headlineMedium)
            Text(if (active.connected) "Connected locally" else if (active.incoming) "Incoming call" else "Calling…", style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FilterChip(active.muted, { state.call = active.copy(muted = !active.muted) }, label = { Text("Mute") })
                FilterChip(active.speaker, { state.call = active.copy(speaker = !active.speaker) }, label = { Text("Speaker") })
            }
            if (!active.connected && !active.incoming) FilledTonalButton(onClick = { state.call = active.copy(connected = true) }) { Text("Connect preview") }
            Button(onClick = { state.endCall() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), modifier = Modifier.size(72.dp), contentPadding = PaddingValues(0.dp), shape = CircleShape) { HuiSymbol("call_end", tint = MaterialTheme.colorScheme.onError) }
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Favorites", "Recents", "Keypad").forEach { tab -> FilterChip(state.phoneTab == tab, { state.phoneTab = tab }, label = { Text(tab) }) }
        }
        when (state.phoneTab) {
            "Favorites" -> LazyColumn { items(state.contacts.filter { it.favorite }) { contact -> ContactRow(contact) { state.placeCall(contact.number) } } }
            "Recents" -> LazyColumn {
                if (state.callHistory.isEmpty()) item { Text("No calls yet", Modifier.padding(24.dp)) }
                items(state.callHistory.toList()) { call -> ListItem(headlineContent = { Text(call.label) }, supportingContent = { Text(call.outcome) }, leadingContent = { HuiSymbol("call") }, modifier = Modifier.clickable { state.placeCall(call.number) }) }
                item { TextButton(onClick = { state.contacts.firstOrNull()?.let { state.receiveCall(it.number) } }) { Text("Simulate incoming call") } }
            }
            else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Text(state.dialedNumber, Modifier.fillMaxWidth().padding(vertical = 24.dp), fontSize = 32.sp, textAlign = TextAlign.Center)
                listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#")).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { digit -> FilledTonalButton(onClick = { if (state.dialedNumber.length < 32) state.dialedNumber += digit }, modifier = Modifier.size(72.dp), contentPadding = PaddingValues(0.dp), shape = CircleShape) { Text(digit, fontSize = 30.sp) } }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { state.dialedNumber += "+" }) { Text("+") }
                    Button(onClick = { state.placeCall() }, modifier = Modifier.size(72.dp), contentPadding = PaddingValues(0.dp), shape = CircleShape) { HuiSymbol("call", size = 32.dp) }
                    IconButton(onClick = { state.dialedNumber = state.dialedNumber.dropLast(1) }) { HuiSymbol("backspace") }
                }
                Text("Calls stay inside this preview", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun MessagesScreen(state: AppsState) {
    val thread = state.conversations.firstOrNull { it.id == state.conversationId }
    if (state.composing) {
        Column(Modifier.padding(24.dp)) {
            Text("New conversation", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(state.newRecipient, { state.newRecipient = it }, label = { Text("Name or number") }, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
            Button(onClick = { state.composeTo(state.newRecipient) }) { Text("Start chat") }
        }
    } else if (thread == null) Column {
        OutlinedTextField(state.messageSearch, { state.messageSearch = it }, modifier = Modifier.fillMaxWidth().padding(16.dp),
            label = { Text("Search messages") }, singleLine = true)
        LazyColumn {
            if (state.matchingConversations.isEmpty()) item { Text("No conversations found", Modifier.padding(20.dp)) }
            items(state.matchingConversations, key = { it.id }) { conversation ->
                val latest = conversation.messages.lastOrNull()
                val summary = latest?.text?.takeIf(String::isNotBlank) ?: latest?.attachment?.title ?: "New conversation"
                ListItem(headlineContent = { Text(conversation.name) },
                    supportingContent = { Text(summary, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    leadingContent = { HuiSymbol("account_circle", size = 48.dp, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { state.openConversation(conversation.id) })
            }
        }
    } else Column(Modifier.fillMaxSize()) {
        var attaching by remember(thread.id) { mutableStateOf(false) }
        Text(thread.name, Modifier.padding(horizontal = 24.dp, vertical = 12.dp), style = MaterialTheme.typography.headlineSmall)
        val scroll = rememberScrollState()
        LaunchedEffect(thread.messages.size) { scroll.scrollTo(scroll.maxValue) }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            thread.messages.forEachIndexed { index, message ->
                var reacting by remember(thread.id, index) { mutableStateOf(false) }
                Surface(Modifier.widthIn(max = 280.dp).align(if (message.fromMe) Alignment.End else Alignment.Start),
                    shape = RoundedCornerShape(20.dp), color = if (message.fromMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        message.attachment?.let { photo ->
                            PreviewScene(photo.palette, Modifier.width(190.dp).height(105.dp).clip(RoundedCornerShape(12.dp)))
                            Text(photo.title, style = MaterialTheme.typography.labelMedium)
                        }
                        if (message.text.isNotBlank()) Text(message.text)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(message.time, style = MaterialTheme.typography.labelSmall)
                            Box {
                                TextButton(onClick = { reacting = true }) { Text(message.reaction ?: "React") }
                                DropdownMenu(reacting, { reacting = false }) {
                                    for (reaction in listOf("👍", "❤️", "😂")) {
                                        DropdownMenuItem(text = { Text(reaction) }, onClick = {
                                            state.reactToMessage(thread.id, index, reaction)
                                            reacting = false
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        TextButton(onClick = { state.receiveMessage(thread.id, "Sounds good. See you soon!") }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Simulate incoming message") }
        state.messageAttachment?.let { photo ->
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(photo.title, Modifier.weight(1f))
                TextButton(onClick = { state.messageAttachment = null }) { Text("Remove photo") }
            }
        }
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                IconButton(onClick = { attaching = true }, modifier = Modifier.semantics { contentDescription = "Attach preview photo" }) {
                    HuiSymbol("attach_file")
                }
                DropdownMenu(attaching, { attaching = false }) {
                    if (state.photos.isEmpty()) DropdownMenuItem(text = { Text("No photos") }, onClick = {}, enabled = false)
                    for (photo in state.photos) DropdownMenuItem(text = { Text(photo.title) }, onClick = {
                        state.messageAttachment = photo
                        attaching = false
                    })
                }
            }
            OutlinedTextField(state.messageDraft, { state.messageDraft = it }, modifier = Modifier.weight(1f), label = { Text("Message") }, maxLines = 4)
            IconButton(onClick = { state.sendMessage() }, enabled = state.messageDraft.isNotBlank() || state.messageAttachment != null,
                modifier = Modifier.semantics { contentDescription = "Send message" }) { HuiSymbol("send") }
        }
    }
}

@Composable
private fun ClockScreen(state: AppsState) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Alarm", "Clock", "Timer", "Stopwatch", "Bedtime").forEach { tab ->
                FilterChip(state.clockTab == tab, { state.clockTab = tab }, label = { Text(tab) })
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            when (state.clockTab) {
                "Alarm" -> {
                    state.alarms.toList().forEach { alarm ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text("%02d:%02d".format(alarm.hour, alarm.minute), style = MaterialTheme.typography.displaySmall); Text(alarm.label) }
                            Switch(alarm.enabled, { checked -> val index = state.alarms.indexOfFirst { it.id == alarm.id }; if (index >= 0) state.alarms[index] = alarm.copy(enabled = checked) })
                            IconButton(onClick = { state.alarms.remove(alarm) }) { HuiSymbol("delete", size = 20.dp) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(state.alarmHour, { state.alarmHour = it.take(2) }, modifier = Modifier.weight(1f), label = { Text("Hour") })
                        OutlinedTextField(state.alarmMinute, { state.alarmMinute = it.take(2) }, modifier = Modifier.weight(1f), label = { Text("Minute") })
                    }
                    Spacer(Modifier.height(24.dp))
                    FloatingActionButton(onClick = { state.addAlarm() }) { HuiSymbol("add") }
                }
                "Timer" -> {
                    Spacer(Modifier.height(48.dp))
                    Text(formatDuration(state.timerRemaining), style = MaterialTheme.typography.displayLarge)
                    OutlinedTextField(state.timerInput, { state.timerInput = it.filter(Char::isDigit).take(5) }, label = { Text("Seconds (1–86400)") }, modifier = Modifier.padding(vertical = 24.dp), enabled = !state.timerRunning)
                    Button(onClick = { if (state.timerRunning) state.cancelTimer() else state.startTimer() }) { Text(if (state.timerRunning) "Cancel" else "Start") }
                }
                "Stopwatch" -> {
                    Spacer(Modifier.height(48.dp))
                    Text(formatDuration(state.stopwatchMillis) + ".%02d".format((state.stopwatchMillis % 1000) / 10), style = MaterialTheme.typography.displayMedium)
                    Row(Modifier.padding(vertical = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        FilledTonalButton(onClick = { state.resetStopwatch() }) { Text("Reset") }
                        Button(onClick = { state.toggleStopwatch() }) { Text(if (state.stopwatchRunning) "Pause" else "Start") }
                        FilledTonalButton(onClick = { state.laps.add(state.stopwatchMillis) }, enabled = state.stopwatchRunning) { Text("Lap") }
                    }
                    state.laps.forEachIndexed { index, millis -> Text("Lap ${index + 1}    ${formatDuration(millis)}", Modifier.padding(8.dp)) }
                }
                "Bedtime" -> {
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
                else -> {
                    Text(state.clockTime, Modifier.padding(top = 80.dp), style = MaterialTheme.typography.displayLarge)
                    Text("Ho Chi Minh City · ${state.clockDate}", textAlign = TextAlign.Center)
                }
            }
        }
    }
}

fun formatDuration(millis: Long): String {
    val seconds = millis / 1000
    return if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60) else "%02d:%02d".format(seconds / 60, seconds % 60)
}

@Composable
private fun CameraScreen(state: AppsState, onOpenApp: (String) -> Unit) {
    var options by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            IconButton(onClick = { state.cameraFlash = !state.cameraFlash }) { HuiSymbol(if (state.cameraFlash) "flash_on" else "flash_off") }
            Box {
                IconButton(onClick = { options = true }, modifier = Modifier.semantics { contentDescription = "Camera options" }) { HuiSymbol("tune") }
                DropdownMenu(options, { options = false }) {
                    DropdownMenuItem(text = { Text("Timer · ${if (state.cameraTimerSeconds == 0) "Off" else "${state.cameraTimerSeconds} s"}") },
                        onClick = { state.cameraTimerSeconds = when (state.cameraTimerSeconds) { 0 -> 3; 3 -> 10; else -> 0 } })
                    DropdownMenuItem(text = { Text("Aspect ratio · ${state.cameraRatio}") },
                        onClick = { state.cameraRatio = when (state.cameraRatio) { "4:3" -> "16:9"; "16:9" -> "1:1"; else -> "4:3" } })
                    DropdownMenuItem(text = { Text(if (state.cameraGrid) "Hide grid" else "Show grid") },
                        onClick = { state.cameraGrid = !state.cameraGrid })
                }
            }
            IconButton(onClick = { state.cameraFront = !state.cameraFront }) { HuiSymbol("flip_camera_android") }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.aspectRatio(state.cameraAspectRatio).clip(RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                PreviewScene(state.photos.size % 3, Modifier.matchParentSize(), state.cameraZoom, state.cameraFront, state.cameraGrid)
                if (state.cameraCountdown > 0) Text("${state.cameraCountdown}", color = Color.White, style = MaterialTheme.typography.displayLarge)
                if (state.recording) Text("Video preview", Modifier.align(Alignment.TopCenter).padding(12.dp), color = Color.White)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(.5f, 1f, 2f, 5f).forEach { zoom -> FilterChip(state.cameraZoom == zoom, { state.cameraZoom = zoom }, label = { Text("${zoom}×") }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            IconButton(onClick = { onOpenApp("photos") }) { HuiSymbol("photo_library", size = 32.dp) }
            Button(onClick = { state.pressShutter() }, modifier = Modifier.size(80.dp).semantics {
                contentDescription = if (state.cameraCountdown > 0) "Cancel countdown" else "Shutter"
            }, contentPadding = PaddingValues(0.dp), shape = CircleShape) {
                val symbol = when {
                    state.cameraCountdown > 0 -> "close"
                    state.recording -> "stop"
                    state.cameraMode == "Video" -> "videocam"
                    else -> "photo_camera"
                }
                HuiSymbol(symbol, size = 36.dp)
            }
            IconButton(onClick = { state.cameraFront = !state.cameraFront }) { HuiSymbol("cameraswitch", size = 32.dp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            listOf("Photo", "Video", "Portrait").forEach { mode -> TextButton(onClick = { state.selectCameraMode(mode) }) { Text(mode, fontWeight = if (state.cameraMode == mode) FontWeight.Bold else FontWeight.Normal) } }
        }
    }
}

@Composable
private fun PreviewScene(palette: Int, modifier: Modifier = Modifier, zoom: Float = 1f, mirrored: Boolean = false, grid: Boolean = false) {
    Canvas(modifier) {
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

@Composable
private fun PhotosScreen(state: AppsState) {
    val selected = state.photos.firstOrNull { it.id == state.selectedPhoto }
    if (selected != null) Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            PreviewScene(selected.palette, Modifier.aspectRatio(selected.aspectRatio), selected.zoom, selected.mirrored)
        }
        Text(selected.title, Modifier.padding(24.dp), style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = { state.photos.remove(selected); state.selectedPhoto = null }) { Text("Delete from preview gallery") }
    } else LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(state.photos, key = { it.id }) { photo ->
            Column(Modifier.clickable { state.selectedPhoto = photo.id }) {
                PreviewScene(photo.palette, Modifier.fillMaxWidth().height(180.dp), photo.zoom, photo.mirrored)
                Text(photo.title, Modifier.padding(8.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ContactsScreen(state: AppsState, onOpenApp: (String) -> Unit) {
    val selected = state.contacts.firstOrNull { it.id == state.selectedContact }
    if (selected != null) Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        HuiSymbol("account_circle", size = 96.dp, tint = MaterialTheme.colorScheme.primary)
        Text(selected.name, Modifier.padding(vertical = 24.dp), style = MaterialTheme.typography.headlineMedium)
        Text(selected.number, style = MaterialTheme.typography.titleLarge)
        Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilledTonalButton(onClick = { state.placeCall(selected.number); onOpenApp("phone") }) { Text("Call") }
            FilledTonalButton(onClick = { state.composeTo(selected.number); onOpenApp("messages") }) { Text("Message") }
        }
    } else Column {
        OutlinedTextField(state.contactQuery, { state.contactQuery = it }, modifier = Modifier.fillMaxWidth().padding(16.dp), label = { Text("Search contacts") })
        LazyColumn { items(state.contacts.filter { (it.name + it.number).contains(state.contactQuery, true) }) { contact -> ContactRow(contact) { state.selectedContact = contact.id } } }
    }
}

@Composable
private fun ContactRow(contact: Contact, click: () -> Unit) {
    ListItem(headlineContent = { Text(contact.name) }, supportingContent = { Text(contact.number) }, leadingContent = { HuiSymbol("account_circle", size = 40.dp, tint = MaterialTheme.colorScheme.primary) }, modifier = Modifier.clickable(onClick = click))
}

@Composable
private fun FilesScreen(state: AppsState) {
    val file = state.selectedFile
    if (file != null) Column(Modifier.padding(24.dp)) {
        Text(file, style = MaterialTheme.typography.headlineSmall)
        Text("This is a sample document in the phone preview. The app does not enumerate the host computer's files.", Modifier.padding(top = 24.dp))
    } else Column {
        Text("Browse", Modifier.padding(24.dp), style = MaterialTheme.typography.headlineMedium)
        listOf("Downloads" to "2 sample files", "Images" to "${state.photos.size} preview images", "Documents" to "Notes.txt", "Audio" to "No audio files").forEach { (name, detail) ->
            ListItem(headlineContent = { Text(name) }, supportingContent = { Text(detail) }, leadingContent = { HuiSymbol("folder", tint = MaterialTheme.colorScheme.primary) }, modifier = Modifier.clickable { state.selectedFile = if (name == "Documents") "Notes.txt" else name })
        }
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
