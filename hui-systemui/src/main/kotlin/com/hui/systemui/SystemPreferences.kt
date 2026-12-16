package com.hui.systemui

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.AtomicMoveNotSupportedException
import java.util.Properties

/** Only preview preferences are persisted; credentials and active unlock attempts are ephemeral. */
object SystemPreferences {
    private fun booleans(s: SystemUiState) = mapOf(
        "wifi" to s::wifi, "mobileData" to s::mobileData, "bluetooth" to s::bluetooth, "airplane" to s::airplane,
        "dnd" to s::dnd, "batterySaver" to s::batterySaver, "autoRotate" to s::autoRotate, "location" to s::location,
        "adaptiveBrightness" to s::adaptiveBrightness, "showNotificationContent" to s::showNotificationContent,
        "gestureNavigation" to s::gestureNavigation, "removeAnimations" to s::removeAnimations, "highContrast" to s::highContrast,
        "showBatteryPercentage" to s::showBatteryPercentage,
        "rtl" to s::rtl, "layoutBounds" to s::layoutBounds, "pointerLocation" to s::pointerLocation,
        "usbDebugging" to s::usbDebugging, "developerOptions" to s::developerOptions, "alwaysOn" to s::alwaysOn,
        "oemUnlocking" to s::oemUnlocking, "keepScreenOn" to s::keepScreenOn,
        "wirelessDebugging" to s::wirelessDebugging, "showTaps" to s::showTaps,
    )
    private fun floats(s: SystemUiState) = mapOf(
        "brightness" to (s::brightness to .01f..1f), "mediaVolume" to (s::mediaVolume to 0f..1f),
        "ringVolume" to (s::ringVolume to 0f..1f), "notificationVolume" to (s::notificationVolume to 0f..1f),
        "callVolume" to (s::callVolume to 0f..1f), "assistantVolume" to (s::assistantVolume to 0f..1f),
        "alarmVolume" to (s::alarmVolume to 0f..1f),
        "fontScale" to (s::fontScale to 1f..2f), "displayScale" to (s::displayScale to .85f..1.25f),
        "animationScale" to (s::animationScale to 0f..10f),
        "windowAnimationScale" to (s::windowAnimationScale to 0f..10f),
        "transitionAnimationScale" to (s::transitionAnimationScale to 0f..10f),
    )
    fun snapshot(s: SystemUiState) = Properties().apply {
        booleans(s).forEach { (name, property) -> setProperty(name, property.get().toString()) }
        floats(s).forEach { (name, pair) -> setProperty(name, pair.first.get().toString()) }
        setProperty("securityMode", s.securityMode.name); setProperty("clockStyle", s.clockStyle.toString())
        setProperty("ringerMode", s.ringerMode); setProperty("usbMode", s.usbMode)
        setProperty("deviceName", s.deviceName)
        s.devToggles.forEach { (key, value) -> setProperty("devToggle.$key", value.toString()) }
        s.devLists.forEach { (key, value) -> setProperty("devList.$key", value) }
        setProperty("notificationHistoryEnabled", s.notificationHistoryEnabled.toString())
        setProperty("tiles", s.tiles.joinToString(",")); setProperty("compactTiles", s.compactTiles.joinToString(","))
    }
    fun restore(s: SystemUiState, p: Properties) {
        booleans(s).forEach { (name, property) -> p.getProperty(name)?.toBooleanStrictOrNull()?.let { property.set(it) } }
        floats(s).forEach { (name, pair) -> p.getProperty(name)?.toFloatOrNull()?.takeIf { it.isFinite() }?.let { pair.first.set(it.coerceIn(pair.second)) } }
        p.getProperty("securityMode")?.let { name -> SecurityMode.entries.firstOrNull { it.name == name }?.let { s.securityMode = it } }
        s.clockStyle = p.getProperty("clockStyle")?.toIntOrNull()?.coerceIn(0, 1) ?: s.clockStyle
        p.getProperty("ringerMode")?.takeIf { it in listOf("Ring", "Vibrate", "Silent") }?.let { s.ringerMode = it }
        p.getProperty("usbMode")?.takeIf { it in listOf("No data transfer", "File transfer", "USB tethering", "PTP", "MIDI") }?.let { s.usbMode = it }
        p.getProperty("deviceName")?.trim()?.takeIf { it.isNotEmpty() }?.let { s.deviceName = it.take(64) }
        s.devToggles.clear()
        p.stringPropertyNames().filter { it.startsWith("devToggle.") }.forEach { name ->
            p.getProperty(name)?.toBooleanStrictOrNull()?.let { s.devToggles[name.removePrefix("devToggle.")] = it }
        }
        s.devLists.clear()
        p.stringPropertyNames().filter { it.startsWith("devList.") }.forEach { name ->
            p.getProperty(name)?.let { s.devLists[name.removePrefix("devList.")] = it.take(64) }
        }
        p.getProperty("notificationHistoryEnabled")?.toBooleanStrictOrNull()?.let { s.notificationHistoryEnabled = it }
        p.getProperty("tiles")?.split(',')?.filter { id -> QuickTiles.all.any { it.id == id } }?.distinct()?.let { s.tiles.clear(); s.tiles.addAll(it) }
        p.getProperty("compactTiles")?.split(',')?.filter { it in s.tiles }?.distinct()?.let { s.compactTiles.clear(); s.compactTiles.addAll(it) }
    }
    fun load(file: File, state: SystemUiState) {
        if (file.exists()) restore(state, Properties().apply { file.inputStream().use { load(it) } })
    }
    fun save(file: File, properties: Properties) {
        file.absoluteFile.parentFile.mkdirs()
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora system preferences") }
        try { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
        catch (_: AtomicMoveNotSupportedException) { Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
