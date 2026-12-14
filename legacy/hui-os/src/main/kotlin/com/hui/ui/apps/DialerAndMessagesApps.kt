@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.hui.ui.apps

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hui.state.HuiOsState
import com.hui.theme.ColdStartFontManager
import com.hui.theme.MaterialSymbol

@Composable
fun DialerApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val telecom = state.telecom

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = state.dialerSearchQuery,
                        onValueChange = { state.dialerSearchQuery = it },
                        singleLine = true,
                        placeholder = { Text("Search contacts & places", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = { MaterialSymbol("search", size = 19.dp) },
                        trailingIcon = { MaterialSymbol("mic", size = 19.dp) },
                        shape = RoundedCornerShape(28.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = cs.surfaceBright,
                            unfocusedContainerColor = cs.surfaceBright,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!telecom.hasVoiceService) {
                        Surface(shape = RoundedCornerShape(12.dp), color = cs.errorContainer, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = telecom.effectiveStatusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp)) {
                    val q = state.dialerSearchQuery.trim()
                    when (state.dialerTab) {
                        0 -> {
                            val favs = state.contacts.filter { it.favorite && (q.isEmpty() || it.name.contains(q, true)) }
                            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Favorites", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant)
                                favs.chunked(2).forEach { pair ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        pair.forEach { contact ->
                                            Surface(
                                                onClick = { state.placeCall(contact.number) },
                                                shape = RoundedCornerShape(22.dp),
                                                color = cs.surfaceBright,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Surface(shape = CircleShape, color = Color(contact.avatarColorHex), modifier = Modifier.size(48.dp)) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(contact.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                    Text(contact.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        1 -> {
                            val logs = state.callHistory.filter { q.isEmpty() || it.name.contains(q, true) || it.number.contains(q, true) }
                            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Recents", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                                if (logs.isEmpty()) {
                                    Text("No recent calls", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                                } else {
                                    logs.forEachIndexed { idx, entry ->
                                        val topR = if (idx == 0) 20.dp else 4.dp
                                        val botR = if (idx == logs.lastIndex) 20.dp else 4.dp
                                        Surface(
                                            onClick = { state.placeCall(entry.number) },
                                            shape = RoundedCornerShape(topR, topR, botR, botR),
                                            color = cs.surfaceBright,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                                    Surface(shape = CircleShape, color = if (entry.missed) cs.errorContainer else cs.primaryContainer, modifier = Modifier.size(38.dp)) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(entry.name.take(1).uppercase(), style = MaterialTheme.typography.titleSmall, color = if (entry.missed) cs.onErrorContainer else cs.onPrimaryContainer, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(entry.name, style = MaterialTheme.typography.titleSmall, color = if (entry.missed) cs.error else cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("${entry.direction} · ${entry.timeLabel}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                                    }
                                                }
                                                MaterialSymbol("call", filled = false, size = 19.dp, tint = cs.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            val list = state.contacts.filter { q.isEmpty() || it.name.contains(q, true) || it.number.contains(q, true) }
                            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Contacts", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                                list.forEachIndexed { idx, c ->
                                    val topR = if (idx == 0) 20.dp else 4.dp
                                    val botR = if (idx == list.lastIndex) 20.dp else 4.dp
                                    Surface(
                                        onClick = { state.selectedContact = c },
                                        shape = RoundedCornerShape(topR, topR, botR, botR),
                                        color = cs.surfaceBright,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Surface(shape = CircleShape, color = Color(c.avatarColorHex), modifier = Modifier.size(36.dp)) {
                                                Box(contentAlignment = Alignment.Center) { Text(c.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold) }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(c.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(c.number, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                            }
                                            MaterialSymbol("chevron_right", size = 18.dp, tint = cs.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                NavigationBar(containerColor = cs.surfaceContainerHigh) {
                    NavigationBarItem(selected = state.dialerTab == 0, onClick = { state.dialerTab = 0 }, icon = { MaterialSymbol("star", filled = state.dialerTab == 0, size = 20.dp) }, label = { Text("Favorites") })
                    NavigationBarItem(selected = state.dialerTab == 1, onClick = { state.dialerTab = 1 }, icon = { MaterialSymbol("schedule", filled = state.dialerTab == 1, size = 20.dp) }, label = { Text("Recents") })
                    NavigationBarItem(selected = state.dialerTab == 2, onClick = { state.dialerTab = 2 }, icon = { MaterialSymbol("contacts", filled = state.dialerTab == 2, size = 20.dp) }, label = { Text("Contacts") })
                }
            }

            // QuickContact detail overlay (AOSP Contacts card)
            state.selectedContact?.let { contact ->
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(shape = CircleShape, color = Color(contact.avatarColorHex), modifier = Modifier.size(64.dp)) {
                                Box(contentAlignment = Alignment.Center) { Text(contact.name.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = Color.White) }
                            }
                            Text(contact.name, style = MaterialTheme.typography.titleLarge)
                            Text(contact.number, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ColdStartFontManager.monoFamily), color = cs.onSurfaceVariant)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { state.placeCall(contact.number) }, modifier = Modifier.weight(1f)) {
                                    MaterialSymbol("call", filled = true, size = 17.dp, tint = cs.onPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Call")
                                }
                                OutlinedButton(
                                    onClick = {
                                        state.selectedContact = null
                                        state.openApp("messages")
                                        state.startOrOpenSmsThread(contact)
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    MaterialSymbol("chat", size = 17.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Message")
                                }
                            }
                            OutlinedButton(onClick = { state.selectedContact = null }, shape = RoundedCornerShape(999.dp)) { Text("Close") }
                        }
                    }
                }
            }

            if (!state.dialpadSheetOpen && state.selectedContact == null) {
                FloatingActionButton(
                    onClick = { state.dialpadSheetOpen = true },
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 92.dp),
                ) {
                    MaterialSymbol("dialpad", filled = true, size = 22.dp, tint = cs.onPrimaryContainer)
                }
            }

            AnimatedVisibility(
                visible = state.dialpadSheetOpen,
                enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
                exit = slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                val keys = listOf(
                    listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                    listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                    listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
                    listOf("*" to "", "0" to "+", "#" to ""),
                )
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = cs.surfaceBright,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { state.dialpadSheetOpen = false }) { MaterialSymbol("close", size = 20.dp) }
                            Text(
                                text = state.dialNumber.ifEmpty { "Enter number" },
                                fontFamily = ColdStartFontManager.brandFamily,
                                fontSize = if (state.dialNumber.isEmpty()) 18.sp else 26.sp,
                                color = if (state.dialNumber.isEmpty()) cs.onSurfaceVariant else cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { if (state.dialNumber.isNotEmpty()) state.dialNumber = state.dialNumber.dropLast(1) }) {
                                MaterialSymbol("backspace", size = 20.dp)
                            }
                        }
                        keys.forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { (d, sub) ->
                                    Surface(
                                        onClick = { if (state.dialNumber.length < 18) state.dialNumber += d },
                                        shape = RoundedCornerShape(999.dp),
                                        color = cs.surfaceContainer,
                                        modifier = Modifier.weight(1f).height(52.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(d, style = MaterialTheme.typography.titleLarge)
                                            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = cs.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { state.placeCall(state.dialNumber.ifEmpty { "911" }) },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (telecom.sosOnly) cs.error else Color(0xFF1E8E3E),
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(0.65f).height(50.dp),
                        ) {
                            MaterialSymbol(if (telecom.sosOnly) "sos" else "call", filled = true, size = 19.dp, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(if (telecom.sosOnly) "SOS Call" else "Call")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessagesApp(state: HuiOsState) {
    val cs = MaterialTheme.colorScheme
    val activeThread = state.smsThreads.firstOrNull { it.id == state.activeSmsThreadId }
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surfaceContainer) {
        AnimatedContent(
            targetState = activeThread?.id to state.messagesNewChatPicker,
            transitionSpec = {
                val forward = targetState.first != null || targetState.second
                if (forward) {
                    (slideInHorizontally(spatial) { it / 3 } + fadeIn(effects)) togetherWith
                        (slideOutHorizontally(spatial) { -it / 6 } + fadeOut(effects))
                } else {
                    (slideInHorizontally(spatial) { -it / 4 } + fadeIn(effects)) togetherWith
                        (slideOutHorizontally(spatial) { it / 3 } + fadeOut(effects))
                }
            },
        ) { (threadId, newChat) ->
            when {
                newChat -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { state.messagesNewChatPicker = false }) { MaterialSymbol("arrow_back", size = 21.dp) }
                            Text("Start chat", style = MaterialTheme.typography.titleLarge)
                        }
                        Text("Select a contact", style = MaterialTheme.typography.labelLarge, color = cs.primary, modifier = Modifier.padding(horizontal = 4.dp))
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            state.contacts.forEachIndexed { idx, c ->
                                val topR = if (idx == 0) 20.dp else 4.dp
                                val botR = if (idx == state.contacts.lastIndex) 20.dp else 4.dp
                                Surface(
                                    onClick = { state.startOrOpenSmsThread(c) },
                                    shape = RoundedCornerShape(topR, topR, botR, botR),
                                    color = cs.surfaceBright,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Surface(shape = CircleShape, color = Color(c.avatarColorHex), modifier = Modifier.size(38.dp)) {
                                            Box(contentAlignment = Alignment.Center) { Text(c.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold) }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(c.name, style = MaterialTheme.typography.titleSmall)
                                            Text(c.number, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                        }
                                        MaterialSymbol("chat", size = 18.dp, tint = cs.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                threadId == null -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextField(
                                value = state.messagesSearchQuery,
                                onValueChange = { state.messagesSearchQuery = it },
                                singleLine = true,
                                placeholder = { Text("Search messages", style = MaterialTheme.typography.bodyMedium) },
                                leadingIcon = { MaterialSymbol("search", size = 19.dp) },
                                trailingIcon = {
                                    Surface(onClick = { state.triggerIncomingSms() }, shape = CircleShape, color = cs.primaryContainer, modifier = Modifier.size(28.dp)) {
                                        Box(contentAlignment = Alignment.Center) { MaterialSymbol("air", filled = true, size = 15.dp, tint = cs.onPrimaryContainer) }
                                    }
                                },
                                shape = RoundedCornerShape(28.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = cs.surfaceBright,
                                    unfocusedContainerColor = cs.surfaceBright,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            val q = state.messagesSearchQuery.trim()
                            val threads = state.smsThreads.filter {
                                q.isEmpty() || it.peerName.contains(q, true) || it.messages.any { m -> m.text.contains(q, true) }
                            }

                            Column(
                                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                if (threads.isEmpty()) {
                                    Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceBright, modifier = Modifier.fillMaxWidth()) {
                                        Text("No conversations", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(18.dp))
                                    }
                                } else {
                                    threads.forEachIndexed { idx, thread ->
                                        val topR = if (idx == 0) 20.dp else 4.dp
                                        val botR = if (idx == threads.lastIndex) 20.dp else 4.dp
                                        Surface(
                                            onClick = { state.openSmsThread(thread.id) },
                                            shape = RoundedCornerShape(topR, topR, botR, botR),
                                            color = cs.surfaceBright,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Surface(shape = CircleShape, color = Color(thread.avatarColorHex), modifier = Modifier.size(42.dp)) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(thread.peerName.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text(
                                                            text = thread.peerName,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (thread.unread) FontWeight.Bold else FontWeight.Medium),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        Text(
                                                            text = thread.messages.lastOrNull()?.timeLabel ?: "",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (thread.unread) cs.primary else cs.onSurfaceVariant,
                                                        )
                                                    }
                                                    Text(
                                                        text = thread.messages.lastOrNull()?.text ?: "Tap to write a message",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (thread.unread) FontWeight.SemiBold else FontWeight.Normal),
                                                        color = if (thread.unread) cs.onSurface else cs.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (thread.unread) Box(modifier = Modifier.size(8.dp).background(cs.primary, CircleShape))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ExtendedFloatingActionButton(
                            onClick = { state.messagesNewChatPicker = true },
                            containerColor = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                            icon = { MaterialSymbol("chat", filled = true, size = 19.dp, tint = cs.onPrimaryContainer) },
                            text = { Text("Start chat") },
                        )
                    }
                }

                else -> {
                    val thread = state.smsThreads.firstOrNull { it.id == threadId } ?: return@AnimatedContent
                    var draft by remember(thread.id) { mutableStateOf("") }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Surface(color = cs.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IconButton(onClick = { state.activeSmsThreadId = null }, modifier = Modifier.size(36.dp)) {
                                    MaterialSymbol("arrow_back", size = 20.dp)
                                }
                                Surface(shape = CircleShape, color = Color(thread.avatarColorHex), modifier = Modifier.size(34.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(thread.peerName.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(thread.peerName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("RCS chat · ${state.telecom.tech.shortBadge.ifEmpty { "Offline" }}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                                IconButton(onClick = { state.placeCall(thread.peerNumber) }, modifier = Modifier.size(36.dp)) {
                                    MaterialSymbol("call", size = 19.dp)
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            thread.messages.forEachIndexed { idx, msg ->
                                val prevSame = idx > 0 && thread.messages[idx - 1].fromMe == msg.fromMe
                                val nextSame = idx < thread.messages.lastIndex && thread.messages[idx + 1].fromMe == msg.fromMe
                                val outerR = 20.dp
                                val innerR = 5.dp
                                val bubbleShape = if (msg.fromMe) {
                                    RoundedCornerShape(outerR, if (prevSame) innerR else outerR, if (nextSame) innerR else outerR, outerR)
                                } else {
                                    RoundedCornerShape(if (prevSame) innerR else outerR, outerR, outerR, if (nextSame) innerR else outerR)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = if (prevSame) 0.dp else 6.dp),
                                    horizontalArrangement = if (msg.fromMe) Arrangement.End else Arrangement.Start,
                                ) {
                                    Surface(
                                        shape = bubbleShape,
                                        color = when {
                                            msg.error -> cs.errorContainer
                                            msg.fromMe -> cs.primary
                                            else -> cs.surfaceBright
                                        },
                                        modifier = Modifier.fillMaxWidth(0.82f),
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = when {
                                                    msg.error -> cs.onErrorContainer
                                                    msg.fromMe -> cs.onPrimary
                                                    else -> cs.onSurface
                                                },
                                            )
                                            if (!nextSame || msg.error) {
                                                Text(
                                                    text = msg.timeLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    color = if (msg.fromMe && !msg.error) cs.onPrimary.copy(alpha = 0.78f) else cs.onSurfaceVariant,
                                                    modifier = Modifier.padding(top = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextField(
                                value = draft,
                                onValueChange = { draft = it },
                                singleLine = true,
                                placeholder = { Text("Text message", style = MaterialTheme.typography.bodyMedium) },
                                shape = RoundedCornerShape(28.dp),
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
                                    state.sendSms(thread.id, draft)
                                    draft = ""
                                },
                                shape = CircleShape,
                                color = cs.primary,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    MaterialSymbol("send", filled = true, size = 19.dp, tint = cs.onPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
