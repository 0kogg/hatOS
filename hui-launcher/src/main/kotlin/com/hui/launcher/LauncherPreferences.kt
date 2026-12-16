package com.hui.launcher

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

data class LauncherPreferences(
    val themedIcons: Boolean, val darkTheme: Boolean, val gridName: String?, val wallpaper: Int,
    val notificationDots: Boolean, val suggestions: Boolean, val folderName: String, val pinnedApps: List<String>,
    val widgets: List<WorkspaceWidget> = emptyList(),
    val folderApps: List<String> = listOf("mail", "maps", "photos"),
) {
    fun applyTo(state: LauncherState) {
        state.themedIcons = themedIcons
        state.darkTheme = darkTheme
        state.gridName = gridName
        state.wallpaper = wallpaper
        state.notificationDots = notificationDots
        state.suggestions = suggestions
        state.folderName = folderName
        state.pinnedApps.clear()
        state.pinnedApps.addAll(pinnedApps)
        state.widgets.clear(); state.widgets.addAll(widgets)
        state.folderApps.clear()
        state.folderApps.addAll(folderApps)
    }

    companion object {
        fun from(state: LauncherState) = LauncherPreferences(state.themedIcons, state.darkTheme, state.gridName,
            state.wallpaper, state.notificationDots, state.suggestions, state.folderName, state.pinnedApps.toList(),
            state.widgets.toList(), state.folderApps.toList())
    }
}

object LauncherPreferencesStore {
    fun load(file: File): LauncherState = LauncherState().also { state ->
        if (!file.exists()) return@also
        val properties = Properties().apply { file.inputStream().use { load(it) } }
        fun bool(key: String, default: Boolean) = properties.getProperty(key)?.toBooleanStrictOrNull() ?: default
        LauncherPreferences(
            bool("themedIcons", false), bool("darkTheme", false),
            properties.getProperty("gridName")?.takeIf { it in setOf("4_by_4", "5_by_5") },
            properties.getProperty("wallpaper")?.toIntOrNull()?.takeIf { it in 0..2 } ?: 0,
            bool("notificationDots", true), bool("suggestions", true),
            properties.getProperty("folderName", "Google").take(40),
            properties.getProperty("pinnedApps")?.split(',')?.filter { id -> LauncherApps.all.any { it.id == id } }?.distinct()
                ?: state.pinnedApps.toList(),
            properties.getProperty("widgets", "").split(';').mapNotNull { encoded ->
                runCatching {
                    val fields = encoded.split(':'); require(fields.size == 6)
                    WorkspaceWidget(fields[0].toInt(), WidgetKind.valueOf(fields[1]), fields[2].toInt(), fields[3].toInt(), fields[4].toInt(), fields[5].toInt())
                        .also { require(it.id > 0 && it.column in 0..4 && it.row in 1..2 && it.spanX in it.kind.minWidth..5 && it.spanY in it.kind.minHeight..2 && it.column + it.spanX <= 5 && it.row + it.spanY <= 3) }
                }.getOrNull()
            }.distinctBy { it.id }.take(10),
            properties.getProperty("folderApps")?.split(',')?.filter { id -> LauncherApps.all.any { it.id == id } }?.distinct()
                ?: state.folderApps.toList(),
        ).applyTo(state)
    }

    fun save(file: File, preferences: LauncherPreferences) {
        file.absoluteFile.parentFile.mkdirs()
        val properties = Properties().apply {
            setProperty("themedIcons", preferences.themedIcons.toString())
            setProperty("darkTheme", preferences.darkTheme.toString())
            setProperty("gridName", preferences.gridName ?: "auto")
            setProperty("wallpaper", preferences.wallpaper.toString())
            setProperty("notificationDots", preferences.notificationDots.toString())
            setProperty("suggestions", preferences.suggestions.toString())
            setProperty("folderName", preferences.folderName)
            setProperty("pinnedApps", preferences.pinnedApps.joinToString(","))
            setProperty("folderApps", preferences.folderApps.joinToString(","))
            setProperty("widgets", preferences.widgets.joinToString(";") { "${it.id}:${it.kind}:${it.column}:${it.row}:${it.spanX}:${it.spanY}" })
        }
        val temp = File(file.absolutePath + ".tmp")
        temp.outputStream().use { properties.store(it, "Aurora launcher preferences") }
        try {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
