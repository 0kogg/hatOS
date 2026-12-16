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
 * Modified for hatOS: local preview persistence for Clock state, following the
 * SystemPreferences pattern (atomic Properties writes under local-data/).
 */
package com.hui.apps

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/** Persists alarms, world cities, bedtime and timers across preview restarts. */
object ClockPreferences {
    fun snapshot(apps: AppsState): Properties = Properties().apply {
        setProperty("alarms.count", apps.alarms.size.toString())
        apps.alarms.forEachIndexed { i, alarm ->
            val p = "alarm.$i."
            setProperty(p + "id", alarm.id.toString())
            setProperty(p + "hour", alarm.hour.toString())
            setProperty(p + "minute", alarm.minute.toString())
            setProperty(p + "enabled", alarm.enabled.toString())
            setProperty(p + "label", alarm.label)
            setProperty(p + "days", alarm.days.sorted().joinToString(","))
            setProperty(p + "vibrate", alarm.vibrate.toString())
            setProperty(p + "ringtone", alarm.ringtone)
            setProperty(p + "snooze", alarm.snoozeMinutes.toString())
        }
        setProperty("cities", apps.worldCities.joinToString(",") { it.zoneId })
        setProperty("bedtime.enabled", apps.bedtimeEnabled.toString())
        apps.bedtimeSchedule?.let { (start, end) ->
            setProperty("bedtime.start", start.toString())
            setProperty("bedtime.end", end.toString())
        }
        setProperty("timers.count", apps.timers.size.toString())
        apps.timers.forEachIndexed { i, timer ->
            val p = "timer.$i."
            setProperty(p + "duration", timer.durationMillis.toString())
            setProperty(p + "remaining", timer.remainingMillis.toString())
            setProperty(p + "running", timer.running.toString())
            setProperty(p + "endEpoch", timer.endAtEpochMillis?.toString() ?: "")
            setProperty(p + "finished", timer.finished.toString())
        }
    }

    fun restore(apps: AppsState, p: Properties) {
        val alarmCount = p.getProperty("alarms.count")?.toIntOrNull() ?: -1
        if (alarmCount >= 0) {
            val restored = (0 until alarmCount).mapNotNull { i ->
                val prefix = "alarm.$i."
                val hour = p.getProperty(prefix + "hour")?.toIntOrNull()?.takeIf { it in 0..23 } ?: return@mapNotNull null
                val minute = p.getProperty(prefix + "minute")?.toIntOrNull()?.takeIf { it in 0..59 } ?: return@mapNotNull null
                Alarm(
                    id = p.getProperty(prefix + "id")?.toIntOrNull() ?: (i + 1),
                    hour = hour, minute = minute,
                    enabled = p.getProperty(prefix + "enabled")?.toBooleanStrictOrNull() ?: true,
                    label = p.getProperty(prefix + "label")?.ifBlank { null } ?: listOf("Good morning", "Weekend").getOrElse(i) { "Alarm" },
                    days = p.getProperty(prefix + "days")?.split(',')?.mapNotNull { it.trim().toIntOrNull() }?.filter { it in 1..7 }?.toSet() ?: emptySet(),
                    vibrate = p.getProperty(prefix + "vibrate")?.toBooleanStrictOrNull() ?: true,
                    ringtone = p.getProperty(prefix + "ringtone")?.ifBlank { null } ?: "Pixel Sound (preview)",
                    snoozeMinutes = p.getProperty(prefix + "snooze")?.toIntOrNull()?.coerceIn(1, 60) ?: 10,
                )
            }
            if (restored.isNotEmpty()) {
                apps.alarms.clear()
                apps.alarms.addAll(restored)
            }
        }
        p.getProperty("cities")?.split(',')?.filter { it.isNotBlank() }?.let { zoneIds ->
            if (zoneIds.isNotEmpty()) {
                apps.worldCities.clear()
                zoneIds.forEach { zoneId ->
                    val label = zoneId.substringAfterLast('/').replace('_', ' ')
                    apps.worldCities.add(WorldCityState(label, zoneId))
                }
            }
        }
        val bedStart = p.getProperty("bedtime.start")?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() }
        val bedEnd = p.getProperty("bedtime.end")?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() }
        if (bedStart != null && bedEnd != null) {
            apps.restoreBedtime(bedStart, bedEnd, p.getProperty("bedtime.enabled")?.toBooleanStrictOrNull() ?: false)
        }
        val timerCount = p.getProperty("timers.count")?.toIntOrNull() ?: 0
        if (timerCount > 0) {
            val now = System.currentTimeMillis()
            apps.timers.clear()
            (0 until timerCount).forEach { i ->
                val prefix = "timer.$i."
                val duration = p.getProperty(prefix + "duration")?.toLongOrNull()?.takeIf { it > 0 } ?: return@forEach
                val entry = apps.addTimer(duration)
                entry.remainingMillis = p.getProperty(prefix + "remaining")?.toLongOrNull()?.coerceIn(0L, duration) ?: duration
                entry.finished = p.getProperty(prefix + "finished")?.toBooleanStrictOrNull() ?: false
                val running = p.getProperty(prefix + "running")?.toBooleanStrictOrNull() ?: false
                val endEpoch = p.getProperty(prefix + "endEpoch")?.toLongOrNull()
                if (running && endEpoch != null) {
                    entry.endAtEpochMillis = endEpoch
                    entry.remainingMillis = (endEpoch - now).coerceAtLeast(0L)
                    entry.running = entry.remainingMillis > 0L
                    if (!entry.running) entry.finished = true
                }
            }
        }
    }

    fun load(file: File, apps: AppsState) {
        if (file.exists()) restore(apps, Properties().apply { file.inputStream().use { load(it) } })
    }

    fun save(file: File, properties: Properties) {
        file.absoluteFile.parentFile.mkdirs()
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora clock preferences") }
        try { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
