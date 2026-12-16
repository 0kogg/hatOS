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
        LauncherApp("contacts", "Contacts", "person", 0xFF1A73E8),
        LauncherApp("files", "Files", "folder", 0xFF4268B0),
        LauncherApp("mail", "Mail", "mail", 0xFFB94B46),
        LauncherApp("maps", "Maps", "map", 0xFF46876C),
        LauncherApp("messages", "Messages", "chat_bubble", 0xFF1A73E8),
        LauncherApp("phone", "Phone", "call", 0xFF1A73E8),
        LauncherApp("photos", "Photos", "photo_library", 0xFFB97A26),
        LauncherApp("browser", "Browser", "language", 0xFF4268B0),
        LauncherApp("settings", "Settings", "settings", 0xFF697483),
    ).sortedBy { it.label }
    fun get(id: String) = all.first { it.id == id }
    // Reference default hotseat (API 36 capture): Phone, Messages, Chrome, Gmail (+ Camera).
    val dock = listOf("phone", "messages", "browser", "mail", "camera")
}

enum class LauncherSurface { HOME, ALL_APPS, OVERVIEW, APP, SPLIT, HOME_SETTINGS, WALLPAPER, WIDGETS }
enum class AppProfile { PERSONAL, WORK, PRIVATE }
data class SplitPair(val first: String, val second: String)

enum class WidgetKind(val title: String, val symbol: String, val minWidth: Int, val minHeight: Int) {
    CLOCK("Clock", "schedule", 2, 1), WEATHER("Weather", "sunny", 2, 1),
    CALENDAR("Calendar", "calendar_month", 2, 2), MUSIC("Music", "music_note", 3, 1),
}
data class WorkspaceWidget(val id: Int, val kind: WidgetKind, val column: Int, val row: Int, val spanX: Int, val spanY: Int)

/** State shared by desktop rendering and verification. App content belongs to Section F. */
class LauncherState(initialSurface: LauncherSurface = LauncherSurface.HOME) {
    var surface by mutableStateOf(initialSurface)
        private set
    var page by mutableStateOf(0)
    var query by mutableStateOf("")
    var appProfile by mutableStateOf(AppProfile.PERSONAL)
        private set
    var privateSpaceOpen by mutableStateOf(false)
        private set
    var activeApp by mutableStateOf<LauncherApp?>(null)
        private set
    val recentApps = mutableStateListOf<String>()
    var splitCandidate by mutableStateOf<String?>(null)
        private set
    var splitPair by mutableStateOf<SplitPair?>(null)
        private set
    var focusedPane by mutableStateOf<String?>(null)
        private set
    var splitFraction by mutableStateOf(.5f)
        private set
    private var quickSwitchOrder: List<String>? = null
    // Pinned default_workspace_5x5 bottom row: Email (x0), Gallery (x1); the x4 Market
    // slot has no catalog analog. Pixel default-workspace composition is logged as a
    // delta in FIDELITY batch 42 (reference page shows only a Google folder + YouTube).
    val pinnedApps = mutableStateListOf("mail", "photos")
    val pageTwoApps = mutableStateListOf(
        "browser", "calculator", "calendar", "camera", "clock",
        "contacts", "files", "maps", "messages", "phone",
    )
    val folderApps = mutableStateListOf("mail", "maps", "photos")
    var editingWorkspace by mutableStateOf(false)
    var overviewActionsOpen by mutableStateOf(false)
    var shortcutsFor by mutableStateOf<String?>(null)
    var folderOpen by mutableStateOf(false)
    var folderName by mutableStateOf("Google")
    var homeMenu by mutableStateOf(false)
    var themedIcons by mutableStateOf(false)
    val darkThemeState = mutableStateOf(false)
    var darkTheme by darkThemeState
    var gridName by mutableStateOf<String?>(null)
    var wallpaper by mutableStateOf(0)
    var notificationDots by mutableStateOf(true)
    var suggestions by mutableStateOf(true)
    // Pinned `ActivityAllAppsContainerView.shouldShowTabs()` returns `mHasWorkApps`:
    // the Personal/Work tab strip (and private-space toggle in it) exists only when a
    // work profile with apps is present. The preview models one by default; set false
    // for a personal-only device (also the reference-emulator state).
    var hasWorkProfile by mutableStateOf(true)
    var homeDate by mutableStateOf("Monday, Dec 14")
    var timeLabel by mutableStateOf("9:41")
    var autoRotateHome by mutableStateOf(false)
    var colorPaletteVariant by mutableStateOf(0)
    val bubbledApps = mutableStateListOf<String>()
    var expandedBubbleApp by mutableStateOf<String?>(null)
    val widgets = mutableStateListOf<WorkspaceWidget>()
    var selectedWidget by mutableStateOf<Int?>(null)
    var widgetQuery by mutableStateOf("")
    var widgetMessage by mutableStateOf<String?>(null)

    private fun widgetFits(widget: WorkspaceWidget, columns: Int, rows: Int): Boolean {
        if (widget.column < 0 || widget.row < 1 || widget.spanX < widget.kind.minWidth || widget.spanY < widget.kind.minHeight ||
            widget.column + widget.spanX > columns || widget.row + widget.spanY > rows - 2) return false
        return widgets.filter { it.id != widget.id }.none {
            widget.column < it.column + it.spanX && widget.column + widget.spanX > it.column && widget.row < it.row + it.spanY && widget.row + widget.spanY > it.row
        }
    }
    fun addWidget(kind: WidgetKind, columns: Int, rows: Int): Boolean {
        for (row in 1 until rows - 2) for (col in 0 until columns) {
            val widget = WorkspaceWidget((widgets.maxOfOrNull { it.id } ?: 0) + 1, kind, col, row, kind.minWidth, kind.minHeight)
            if (widgetFits(widget, columns, rows)) { widgets.add(widget); selectedWidget = widget.id; widgetMessage = null; home(); return true }
        }
        widgetMessage = "No room on this page. Remove or resize a widget, or choose a larger grid."
        return false
    }
    fun moveWidget(id: Int, column: Int, row: Int, columns: Int, rows: Int): Boolean {
        val index = widgets.indexOfFirst { it.id == id }; if (index < 0) return false
        val moved = widgets[index].copy(column = column, row = row)
        if (!widgetFits(moved, columns, rows)) return false
        widgets[index] = moved; return true
    }
    fun resizeWidget(id: Int, x: Int, y: Int, columns: Int, rows: Int): Boolean {
        val index = widgets.indexOfFirst { it.id == id }; if (index < 0) return false
        val resized = widgets[index].copy(spanX = x, spanY = y)
        if (!widgetFits(resized, columns, rows)) return false
        widgets[index] = resized; return true
    }

    fun quickSwitch(direction: Int) {
        if (direction == 0) return
        val apps = quickSwitchOrder ?: recentApps.toList()
        if (apps.size < 2) return
        val index = apps.indexOf(activeApp?.id).coerceAtLeast(0)
        val next = (index + direction).coerceIn(0, apps.lastIndex)
        if (next != index) {
            launch(apps[next])
            quickSwitchOrder = apps
        }
    }

    val filteredApps: List<LauncherApp> get() {
        val apps = when (appProfile) {
            AppProfile.PERSONAL -> LauncherApps.all
            AppProfile.WORK -> LauncherApps.all.filter { it.id in setOf("calendar", "contacts", "files", "mail") }
            AppProfile.PRIVATE -> if (privateSpaceOpen) LauncherApps.all.filter { it.id in setOf("files", "photos") } else emptyList()
        }
        return apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }

    fun selectAppProfile(profile: AppProfile) {
        appProfile = profile
        query = ""
        if (profile != AppProfile.PRIVATE) privateSpaceOpen = false
    }

    fun togglePrivateSpace() {
        if (appProfile == AppProfile.PRIVATE) privateSpaceOpen = !privateSpaceOpen
    }

    fun show(surface: LauncherSurface) {
        if (surface != LauncherSurface.HOME) editingWorkspace = false
        overviewActionsOpen = false
        if (surface == LauncherSurface.SPLIT && splitPair == null) return
        if (surface != LauncherSurface.OVERVIEW) splitCandidate = null
        shortcutsFor = null
        homeMenu = false
        folderOpen = false
        if (surface != LauncherSurface.APP) quickSwitchOrder = null
        if (surface != LauncherSurface.ALL_APPS) privateSpaceOpen = false
        this.surface = surface
        if (surface == LauncherSurface.ALL_APPS) selectAppProfile(AppProfile.PERSONAL)
    }

    fun launch(id: String) {
        quickSwitchOrder = null
        activeApp = LauncherApps.get(id)
        recordRecent(id)
        show(LauncherSurface.APP)
    }

    private fun recordRecent(id: String) {
        recentApps.remove(id)
        recentApps.add(0, id)
    }

    fun beginSplit(id: String) {
        if (surface == LauncherSurface.OVERVIEW && id in recentApps) splitCandidate = id
    }

    fun cancelSplit() { splitCandidate = null }

    fun completeSplit(id: String) {
        val first = splitCandidate ?: return
        if (id == first || LauncherApps.all.none { it.id == id }) return
        splitPair = SplitPair(first, id)
        splitFraction = .5f
        focusedPane = id
        recordRecent(first)
        recordRecent(id)
        show(LauncherSurface.SPLIT)
    }

    fun focusPane(id: String) {
        val pair = splitPair ?: return
        if (id == pair.first || id == pair.second) focusedPane = id
    }

    fun resizeSplit(fraction: Float) {
        if (fraction.isFinite()) splitFraction = fraction.coerceIn(.3f, .7f)
    }

    fun exitSplit(id: String) {
        val pair = splitPair ?: return
        if (id != pair.first && id != pair.second) return
        splitPair = null
        focusedPane = null
        launch(id)
    }

    fun home() = show(LauncherSurface.HOME)
    fun back() {
        when {
            overviewActionsOpen -> overviewActionsOpen = false
            shortcutsFor != null -> shortcutsFor = null
            homeMenu -> homeMenu = false
            folderOpen -> folderOpen = false
            editingWorkspace -> editingWorkspace = false
            selectedWidget != null -> selectedWidget = null
            splitCandidate != null -> cancelSplit()
            surface == LauncherSurface.SPLIT -> focusedPane?.let(::exitSplit)
            surface == LauncherSurface.ALL_APPS && query.isNotEmpty() -> query = ""
            surface == LauncherSurface.ALL_APPS && appProfile != AppProfile.PERSONAL -> selectAppProfile(AppProfile.PERSONAL)
            else -> home()
        }
    }

    fun removeRecent(id: String) {
        quickSwitchOrder = null
        recentApps.remove(id)
        if (activeApp?.id == id) activeApp = null
        if (splitCandidate == id) cancelSplit()
        splitPair?.let { pair ->
            if (id == pair.first || id == pair.second) {
                splitPair = null
                focusedPane = null
                if (surface == LauncherSurface.SPLIT) launch(if (id == pair.first) pair.second else pair.first)
            }
        }
    }

    fun clearRecents() {
        recentApps.clear()
        activeApp = null
        splitPair = null
        focusedPane = null
        home()
    }

    fun pin(id: String) {
        if (id !in pinnedApps) pinnedApps.add(id)
        home()
    }

    fun reorderPinned(id: String, index: Int) {
        val from = pinnedApps.indexOf(id)
        if (from < 0 || index !in pinnedApps.indices || from == index) return
        pinnedApps.removeAt(from)
        pinnedApps.add(index, id)
    }

    fun reorderPageTwo(id: String, index: Int) {
        val from = pageTwoApps.indexOf(id)
        if (from < 0 || index !in pageTwoApps.indices || from == index) return
        pageTwoApps.removeAt(from)
        pageTwoApps.add(index, id)
    }

    fun moveAppToPage(id: String, targetPage: Int, targetIndex: Int = -1) {
        if (targetPage == 0) {
            pageTwoApps.remove(id)
            folderApps.remove(id)
            val idx = if (targetIndex >= 0) targetIndex.coerceIn(0, pinnedApps.size) else pinnedApps.size
            if (id in pinnedApps) {
                reorderPinned(id, idx.coerceAtMost(pinnedApps.lastIndex))
            } else {
                pinnedApps.add(idx, id)
            }
        } else {
            pinnedApps.remove(id)
            folderApps.remove(id)
            val idx = if (targetIndex >= 0) targetIndex.coerceIn(0, pageTwoApps.size) else pageTwoApps.size
            if (id in pageTwoApps) {
                reorderPageTwo(id, idx.coerceAtMost(pageTwoApps.lastIndex))
            } else {
                pageTwoApps.add(idx, id)
            }
        }
    }

    fun movePinToFolder(id: String) {
        val removed = pinnedApps.remove(id) || pageTwoApps.remove(id)
        if (removed && id !in folderApps) folderApps.add(id)
    }

    fun moveFolderAppToHome(id: String) {
        if (folderApps.remove(id) && id !in pinnedApps) pinnedApps.add(id)
    }

    fun toggleBubble(id: String) {
        if (id in bubbledApps) {
            removeBubble(id)
        } else if (LauncherApps.all.any { it.id == id }) {
            bubbledApps.add(id)
            expandedBubbleApp = id
        }
    }

    fun removeBubble(id: String) {
        bubbledApps.remove(id)
        if (expandedBubbleApp == id) expandedBubbleApp = bubbledApps.firstOrNull()
    }

    fun collapseBubble() {
        expandedBubbleApp = null
    }
}
