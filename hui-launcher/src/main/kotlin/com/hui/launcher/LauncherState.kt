package com.hui.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class LauncherApp(val id: String, val label: String, val symbol: String, val color: Long)

object LauncherApps {
    val all = listOf(
        LauncherApp("calculator", "Calculator", "calculate", 0xFF356859),
        LauncherApp("calendar", "Calendar", "calendar_month", 0xFF4268B0),
        LauncherApp("camera", "Camera", "photo_camera", 0xFF5A6170),
        LauncherApp("clock", "Clock", "schedule", 0xFF4268B0),
        LauncherApp("contacts", "Contacts", "person", 0xFF4268B0),
        LauncherApp("files", "Files", "folder", 0xFF4268B0),
        LauncherApp("mail", "Mail", "mail", 0xFFB94B46),
        LauncherApp("maps", "Maps", "map", 0xFF46876C),
        LauncherApp("messages", "Messages", "chat_bubble", 0xFF4268B0),
        LauncherApp("phone", "Phone", "call", 0xFF4268B0),
        LauncherApp("photos", "Photos", "photo_library", 0xFFB97A26),
        LauncherApp("browser", "Browser", "language", 0xFF4268B0),
        LauncherApp("settings", "Settings", "settings", 0xFF697483),
    ).sortedBy { it.label }
    fun get(id: String) = all.first { it.id == id }
    val dock = listOf("phone", "messages", "maps", "browser", "camera")
}

enum class LauncherSurface { HOME, ALL_APPS, OVERVIEW, APP, HOME_SETTINGS, WALLPAPER }

/** State shared by desktop rendering and verification. App content belongs to Section F. */
class LauncherState(initialSurface: LauncherSurface = LauncherSurface.HOME) {
    var surface by mutableStateOf(initialSurface)
        private set
    var page by mutableStateOf(0)
    var query by mutableStateOf("")
    var activeApp by mutableStateOf<LauncherApp?>(null)
        private set
    val recentApps = mutableStateListOf<String>()
    val pinnedApps = mutableStateListOf("mail", "photos", "settings")
    var shortcutsFor by mutableStateOf<String?>(null)
    var folderOpen by mutableStateOf(false)
    var folderName by mutableStateOf("Google")
    var homeMenu by mutableStateOf(false)
    var themedIcons by mutableStateOf(false)
    var darkTheme by mutableStateOf(false)
    var gridName by mutableStateOf<String?>(null)
    var wallpaper by mutableStateOf(0)
    var notificationDots by mutableStateOf(true)
    var suggestions by mutableStateOf(true)

    val filteredApps get() = LauncherApps.all.filter { it.label.contains(query.trim(), ignoreCase = true) }

    fun show(surface: LauncherSurface) {
        shortcutsFor = null
        homeMenu = false
        folderOpen = false
        this.surface = surface
        if (surface == LauncherSurface.ALL_APPS) query = ""
    }

    fun launch(id: String) {
        activeApp = LauncherApps.get(id)
        recentApps.remove(id)
        recentApps.add(0, id)
        show(LauncherSurface.APP)
    }

    fun home() = show(LauncherSurface.HOME)
    fun back() {
        when {
            shortcutsFor != null -> shortcutsFor = null
            homeMenu -> homeMenu = false
            folderOpen -> folderOpen = false
            surface == LauncherSurface.ALL_APPS && query.isNotEmpty() -> query = ""
            else -> home()
        }
    }

    fun removeRecent(id: String) {
        recentApps.remove(id)
        if (activeApp?.id == id) activeApp = null
    }

    fun pin(id: String) {
        if (id !in pinnedApps) pinnedApps.add(id)
        home()
    }
}
