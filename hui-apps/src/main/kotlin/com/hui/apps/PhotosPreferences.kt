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
 * Modified for hatOS: local preview persistence for the photo library,
 * following the SystemPreferences pattern (atomic Properties writes under
 * local-data/). On device this data lives in MediaStore storage.
 */
package com.hui.apps

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Persists library photos (scene/favorite/trash/date/location/size) across restarts. */
object PhotosPreferences {
    fun snapshot(apps: AppsState): Properties = Properties().apply {
        setProperty("photos.count", apps.photos.size.toString())
        apps.photos.forEachIndexed { i, photo ->
            val p = "photo.$i."
            setProperty(p + "id", photo.id.toString())
            setProperty(p + "title", photo.title)
            setProperty(p + "palette", photo.palette.toString())
            setProperty(p + "zoom", photo.zoom.toString())
            setProperty(p + "mirrored", photo.mirrored.toString())
            setProperty(p + "aspect", photo.aspectRatio.toString())
            setProperty(p + "favorite", photo.favorite.toString())
            setProperty(p + "trashed", photo.trashed.toString())
            setProperty(p + "created", photo.createdMillis.toString())
            setProperty(p + "location", photo.location)
            setProperty(p + "size", photo.sizeBytes.toString())
            setProperty(p + "folder", photo.folder)
        }
    }

    fun restore(apps: AppsState, p: Properties) {
        val count = p.getProperty("photos.count")?.toIntOrNull() ?: -1
        if (count < 0) return
        val restored = (0 until count).mapNotNull { i ->
            val prefix = "photo.$i."
            val id = p.getProperty(prefix + "id")?.toIntOrNull() ?: return@mapNotNull null
            PreviewPhoto(
                id = id,
                title = p.getProperty(prefix + "title") ?: "IMG_$id.jpg",
                palette = p.getProperty(prefix + "palette")?.toIntOrNull() ?: 0,
                zoom = p.getProperty(prefix + "zoom")?.toFloatOrNull() ?: 1f,
                mirrored = p.getProperty(prefix + "mirrored")?.toBooleanStrictOrNull() ?: false,
                aspectRatio = p.getProperty(prefix + "aspect")?.toFloatOrNull() ?: (3f / 4f),
                favorite = p.getProperty(prefix + "favorite")?.toBooleanStrictOrNull() ?: false,
                trashed = p.getProperty(prefix + "trashed")?.toBooleanStrictOrNull() ?: false,
                createdMillis = p.getProperty(prefix + "created")?.toLongOrNull() ?: 0L,
                location = p.getProperty(prefix + "location") ?: "",
                sizeBytes = p.getProperty(prefix + "size")?.toLongOrNull()?.coerceAtLeast(0L) ?: 2_400_000L,
                folder = p.getProperty(prefix + "folder") ?: "Pictures",
            )
        }
        apps.photos.clear()
        apps.photos.addAll(restored)
        if (apps.selectedPhoto != null && apps.photoById(apps.selectedPhoto) == null) apps.selectedPhoto = null
        apps.selectedPhotoIds.removeAll { id -> apps.photoById(id) == null }
    }

    fun load(file: File, apps: AppsState) {
        if (file.exists()) restore(apps, Properties().apply { file.inputStream().use { load(it) } })
    }

    fun save(file: File, properties: Properties) {
        file.absoluteFile.parentFile.mkdirs()
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora photos preferences") }
        try { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
