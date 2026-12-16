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
 * Modified for hatOS: local preview persistence for the call log, following
 * the SystemPreferences pattern (atomic Properties writes under local-data/).
 */
package com.hui.apps

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Persists call-history entries (number/label/outcome/timestamp/duration). */
object CallLogPreferences {
    fun snapshot(apps: AppsState): Properties = Properties().apply {
        setProperty("calls.count", apps.callHistory.size.toString())
        apps.callHistory.forEachIndexed { i, entry ->
            val p = "call.$i."
            setProperty(p + "number", entry.number)
            setProperty(p + "label", entry.label)
            setProperty(p + "outcome", entry.outcome)
            setProperty(p + "timestamp", entry.timestampMillis.toString())
            setProperty(p + "duration", entry.durationSeconds.toString())
        }
    }

    fun restore(apps: AppsState, p: Properties) {
        val count = p.getProperty("calls.count")?.toIntOrNull() ?: 0
        if (count <= 0) return
        val entries = (0 until count).mapNotNull { i ->
            val prefix = "call.$i."
            val number = p.getProperty(prefix + "number") ?: return@mapNotNull null
            val outcome = p.getProperty(prefix + "outcome")?.takeIf { it in listOf("Outgoing", "Incoming", "Missed", "Declined") } ?: "Outgoing"
            CallEntry(
                number = number,
                label = p.getProperty(prefix + "label") ?: number,
                outcome = outcome,
                timestampMillis = p.getProperty(prefix + "timestamp")?.toLongOrNull() ?: 0L,
                durationSeconds = p.getProperty(prefix + "duration")?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            )
        }
        if (entries.isNotEmpty()) {
            apps.callHistory.clear()
            apps.callHistory.addAll(entries)
        }
    }

    fun load(file: File, apps: AppsState) {
        if (file.exists()) restore(apps, Properties().apply { file.inputStream().use { load(it) } })
    }

    fun save(file: File, properties: Properties) {
        file.absoluteFile.parentFile.mkdirs()
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora call log preferences") }
        try { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
