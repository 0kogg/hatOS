/*
 * Copyright (C) 2026 hatOS contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Modified for hatOS: local preview persistence for Messages state, following
 * the SystemPreferences pattern (atomic Properties writes under local-data/).
 * On device this data lives in the telephony provider storage.
 */
package com.hui.apps

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Persists conversations (flags, messages, reactions, attachments by photo id). */
object MessagesPreferences {
    fun snapshot(apps: AppsState): Properties = Properties().apply {
        setProperty("conversations.count", apps.conversations.size.toString())
        apps.conversations.forEachIndexed { i, thread ->
            val p = "conversation.$i."
            setProperty(p + "id", thread.id)
            setProperty(p + "name", thread.name)
            setProperty(p + "number", thread.number)
            setProperty(p + "archived", thread.archived.toString())
            setProperty(p + "muted", thread.muted.toString())
            setProperty(p + "blocked", thread.blocked.toString())
            setProperty(p + "unread", thread.unread.toString())
            setProperty(p + "unreadCount", thread.unreadCount.toString())
            setProperty(p + "lastActivity", thread.lastActivityMillis.toString())
            setProperty(p + "messages.count", thread.messages.size.toString())
            thread.messages.forEachIndexed { j, message ->
                val mp = p + "message.$j."
                setProperty(mp + "text", message.text)
                setProperty(mp + "fromMe", message.fromMe.toString())
                setProperty(mp + "time", message.time)
                setProperty(mp + "timestamp", message.timestampMillis.toString())
                setProperty(mp + "reaction", message.reaction ?: "")
                setProperty(mp + "photoId", message.attachment?.id?.toString() ?: "")
            }
        }
        setProperty("archived.shown", apps.showingArchived.toString())
    }

    fun restore(apps: AppsState, p: Properties) {
        val count = p.getProperty("conversations.count")?.toIntOrNull() ?: -1
        if (count < 0) return
        val restored = (0 until count).mapNotNull { i ->
            val prefix = "conversation.$i."
            val id = p.getProperty(prefix + "id")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val messageCount = p.getProperty(prefix + "messages.count")?.toIntOrNull() ?: 0
            val messages = (0 until messageCount).map { j ->
                val mp = prefix + "message.$j."
                Message(
                    text = p.getProperty(mp + "text") ?: "",
                    fromMe = p.getProperty(mp + "fromMe")?.toBooleanStrictOrNull() ?: false,
                    time = p.getProperty(mp + "time") ?: "9:41",
                    timestampMillis = p.getProperty(mp + "timestamp")?.toLongOrNull() ?: 0L,
                    reaction = p.getProperty(mp + "reaction")?.takeIf { it.isNotBlank() },
                    attachment = p.getProperty(mp + "photoId")?.toIntOrNull()
                        ?.let { photoId -> apps.photos.firstOrNull { it.id == photoId } },
                )
            }
            Conversation(
                id = id,
                name = p.getProperty(prefix + "name") ?: id,
                number = p.getProperty(prefix + "number") ?: "",
                messages = messages,
                archived = p.getProperty(prefix + "archived")?.toBooleanStrictOrNull() ?: false,
                muted = p.getProperty(prefix + "muted")?.toBooleanStrictOrNull() ?: false,
                blocked = p.getProperty(prefix + "blocked")?.toBooleanStrictOrNull() ?: false,
                unread = p.getProperty(prefix + "unread")?.toBooleanStrictOrNull() ?: false,
                unreadCount = p.getProperty(prefix + "unreadCount")?.toIntOrNull()
                    ?: if (p.getProperty(prefix + "unread")?.toBooleanStrictOrNull() == true) 1 else 0,
                lastActivityMillis = p.getProperty(prefix + "lastActivity")?.toLongOrNull() ?: 0L,
            )
        }
        // Even an empty persisted list is authoritative (all conversations deleted).
        apps.conversations.clear()
        apps.conversations.addAll(restored)
        if (apps.conversationId != null && apps.conversations.none { it.id == apps.conversationId }) apps.conversationId = null
    }

    fun load(file: File, apps: AppsState) {
        if (file.exists()) restore(apps, Properties().apply { file.inputStream().use { load(it) } })
    }

    fun save(file: File, properties: Properties) {
        file.absoluteFile.parentFile.mkdirs()
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora messages preferences") }
        try { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
