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
 * Modified for hatOS: local preview persistence for Camera settings,
 * following the SystemPreferences pattern (atomic Properties writes under
 * local-data/). On device these live in Camera2 shared preferences.
 */
package com.hui.apps

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Persists capture settings (mode/zoom/flash/HDR/front/ratio/grid/timer). */
object CameraPreferences {
    fun snapshot(apps: AppsState): Properties = Properties().apply {
        setProperty("mode", apps.cameraMode)
        setProperty("zoom", apps.cameraZoom.toString())
        setProperty("flashMode", apps.cameraFlashMode)
        setProperty("flash", apps.cameraFlash.toString())
        setProperty("hdr", apps.cameraHdr.toString())
        setProperty("front", apps.cameraFront.toString())
        setProperty("ratio", apps.cameraRatio)
        setProperty("grid", apps.cameraGrid.toString())
        setProperty("timer", apps.cameraTimerSeconds.toString())
    }

    fun restore(apps: AppsState, p: Properties) {
        p.getProperty("mode")?.takeIf { it in apps.cameraModes }?.let { apps.cameraMode = it }
        p.getProperty("zoom")?.toFloatOrNull()?.takeIf { it > 0f }?.let { apps.cameraZoom = it }
        p.getProperty("flashMode")?.takeIf { it in listOf("Off", "Auto", "On") }?.let { apps.setFlashMode(it) }
            ?: p.getProperty("flash")?.toBooleanStrictOrNull()?.let { apps.setFlashMode(if (it) "On" else "Off") }
        p.getProperty("hdr")?.toBooleanStrictOrNull()?.let { apps.cameraHdr = it }
        p.getProperty("front")?.toBooleanStrictOrNull()?.let { apps.cameraFront = it }
        p.getProperty("ratio")?.takeIf { it in listOf("4:3", "16:9", "1:1", "Full") }?.let { apps.cameraRatio = it }
        p.getProperty("grid")?.toBooleanStrictOrNull()?.let { apps.cameraGrid = it }
        p.getProperty("timer")?.toIntOrNull()?.takeIf { it in listOf(0, 3, 10) }?.let { apps.cameraTimerSeconds = it }
    }

    fun load(file: File, apps: AppsState) {
        if (file.exists()) restore(apps, Properties().apply { file.inputStream().use { load(it) } })
    }

    fun save(file: File, properties: Properties) {
        file.absoluteFile.parentFile.mkdirs()
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora camera preferences") }
        try { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
