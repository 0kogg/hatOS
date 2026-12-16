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
 * Modified for hatOS: local preview persistence for Files state, following
 * the SystemPreferences pattern (atomic Properties writes under local-data/).
 * On device this data lives behind DocumentsProvider storage.
 */
package com.hui.apps

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Persists the preview file list (entries, flags, trash) across restarts. */
object FilesPreferences {
    fun snapshot(apps: AppsState): Properties = Properties().apply {
        setProperty("files.count", apps.files.size.toString())
        apps.files.forEachIndexed { i, entry ->
            val p = "file.$i."
            setProperty(p + "id", entry.id)
            setProperty(p + "name", entry.name)
            setProperty(p + "folder", entry.isFolder.toString())
            setProperty(p + "folderId", entry.folderId)
            setProperty(p + "size", entry.sizeBytes.toString())
            setProperty(p + "modified", entry.modifiedMillis.toString())
            setProperty(p + "mime", entry.mimeType)
            setProperty(p + "starred", entry.starred.toString())
            setProperty(p + "trashed", entry.trashed.toString())
            setProperty(p + "hidden", entry.hidden.toString())
            setProperty(p + "photoId", entry.photoId?.toString() ?: "")
        }
        setProperty("sort", apps.fileSort.name)
        setProperty("grid", apps.fileGridView.toString())
        setProperty("showHidden", apps.showHiddenFiles.toString())
    }

    fun restore(apps: AppsState, p: Properties) {
        val count = p.getProperty("files.count")?.toIntOrNull() ?: -1
        if (count >= 0) {
            val restored = (0 until count).mapNotNull { i ->
                val prefix = "file.$i."
                val id = p.getProperty(prefix + "id")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                FileEntry(
                    id = id,
                    name = p.getProperty(prefix + "name") ?: id,
                    isFolder = p.getProperty(prefix + "folder")?.toBooleanStrictOrNull() ?: false,
                    folderId = p.getProperty(prefix + "folderId") ?: "documents",
                    sizeBytes = p.getProperty(prefix + "size")?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                    modifiedMillis = p.getProperty(prefix + "modified")?.toLongOrNull() ?: 0L,
                    mimeType = p.getProperty(prefix + "mime") ?: "text/plain",
                    starred = p.getProperty(prefix + "starred")?.toBooleanStrictOrNull() ?: false,
                    trashed = p.getProperty(prefix + "trashed")?.toBooleanStrictOrNull() ?: false,
                    hidden = p.getProperty(prefix + "hidden")?.toBooleanStrictOrNull() ?: false,
                    photoId = p.getProperty(prefix + "photoId")?.toIntOrNull(),
                )
            }
            apps.files.clear()
            apps.files.addAll(restored)
            if (apps.selectedFile != null && apps.fileById(apps.selectedFile) == null) apps.selectedFile = null
        }
        p.getProperty("sort")?.let { name ->
            runCatching { FileSort.valueOf(name) }.getOrNull()?.let { apps.fileSort = it }
        }
        p.getProperty("grid")?.toBooleanStrictOrNull()?.let { apps.fileGridView = it }
        p.getProperty("showHidden")?.toBooleanStrictOrNull()?.let { apps.showHiddenFiles = it }
    }

    fun load(file: File, apps: AppsState) {
        if (file.exists()) restore(apps, Properties().apply { file.inputStream().use { load(it) } })
    }

    fun save(file: File, properties: Properties) {
        file.absoluteFile.parentFile.mkdirs()
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora files preferences") }
        try { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
