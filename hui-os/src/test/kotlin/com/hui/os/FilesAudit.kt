package com.hui.os

import androidx.compose.ui.geometry.Offset
import com.hui.os.ui.HuiPhoneRoot
import com.hui.os.ui.PhoneState
import com.hui.os.verify.HuiHeadlessHost
import com.hui.tokens.dimen.UiConfiguration
import java.io.File
import java.time.LocalDateTime
import javax.imageio.ImageIO

/**
 * Audit harness for Files (Step 0 pre-port; post-port scenarios verify the
 * DocumentsUI-structured browse/search/sort/selection flows).
 * Drives HuiPhoneRoot through HuiHeadlessHost; captures under build/files-audit/.
 */
private val config = UiConfiguration.Pixel10Primary

private fun phone() = PhoneState(
    initiallyLocked = false,
    clock = { LocalDateTime.of(2026, 12, 14, 9, 41) },
).apply { system.removeAnimations = true }

private fun capture(dir: File, name: String, state: PhoneState, profile: UiConfiguration = config) {
    HuiHeadlessHost(profile.orientedWidthPx, profile.orientedHeightPx, profile.effectiveDensity, profile.fontScale) {
        HuiPhoneRoot(profile, state)
    }.use { host ->
        val time = 2_000_000_000L
        host.renderFrame(time)
        ImageIO.write(host.renderFrame(time + 1_000_000_000L), "PNG", File(dir, "$name.png"))
    }
    println("capture $name")
}

fun main() {
    val dir = File("build/files-audit").apply { mkdirs() }
    println("== Files Step 0 audit ==")

    capture(dir, "A_browse", phone().apply { openApp("files") })
    capture(dir, "A_downloads", phone().apply { openApp("files"); apps.openFileFolder("downloads") })
    capture(dir, "A_detail", phone().apply { openApp("files"); apps.selectedFile = apps.files.first { it.name == "Notes.txt" }.id })
    capture(dir, "A_dark", phone().apply { system.darkTheme = true; openApp("files") })
    capture(dir, "A_font20", phone().apply { system.fontScale = 2f; openApp("files") }, config)
    capture(dir, "A_landscape", phone().apply { openApp("files") }, config.copy(isLandscape = true))

    val state = phone()
    state.openApp("files")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, state)
    }.use { host ->
        var time = 5_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        fun tap(at: Offset) { host.sendTouchDown(at.x, at.y); frame(); host.sendTouchUp(at.x, at.y); repeat(3) { frame() } }
        fun tapLabel(label: String) = host.centerOfLabel(label).let { tap(it) }
        fun probe(label: String) = runCatching { host.centerOfLabel(label) }.isSuccess
        frame()

        // B1. Tap a browse row.
        runCatching { tapLabel("Downloads") }
        repeat(3) { frame() }
        println("B1 after tapping Downloads: selected=${state.apps.selectedFile}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B1_detail_tap.png"))

        // B2. Back returns to browse.
        state.apps.back("files")
        println("B2 after back: selected=${state.apps.selectedFile}")

        // B3. Documents row jumps straight to a sample file.
        runCatching { tapLabel("Documents") }
        repeat(3) { frame() }
        println("B3 after tapping Documents: selected=${state.apps.selectedFile}")
        state.apps.back("files")

        // B4. Affordance probes on the browse surface.
        frame()
        for (label in listOf("Search", "Sort by", "Grid view", "List view", "New folder", "Recent", "Starred")) {
            println("B4 browse affordance '$label' present: ${probe(label)}")
        }

        // B5. Persistence: fresh state (selectedFile is session-only in the old impl).
        val fresh = phone()
        println("B5 fresh selectedFile=${fresh.apps.selectedFile} files=${fresh.apps.files.size}")

        // B6. Images row detail is derived from the preview photo count.
        println("B6 photos=${state.apps.photos.size} (Images row subtitle is derived from this at composition)")

        // ---- Post-port scenarios (valid after the DocumentsUI port) ----
        // B7. Root folders + recent files state.
        println("B7 roots=${state.apps.fileRoots.map { it.id }} recent=${state.apps.recentFiles().map { it.name }}")

        // B8. Search as-you-type filtering.
        state.apps.fileSearch = "notes"
        println("B8 search 'notes': ${state.apps.searchFiles().map { it.name }}")
        state.apps.fileSearch = "img"
        println("B8 search 'img': ${state.apps.searchFiles().map { it.name }}")
        state.apps.fileSearch = ""

        // B9. Sort orders.
        state.apps.fileSort = com.hui.apps.FileSort.NameAsc
        println("B9 name sort: ${state.apps.sortedFiles(state.apps.filesInCurrentFolder()).map { it.name }}")
        state.apps.fileSort = com.hui.apps.FileSort.SizeDesc
        println("B9 size sort: ${state.apps.sortedFiles(state.apps.filesInCurrentFolder()).map { it.name to it.sizeBytes }}")

        // B10. Selection mode + actions (trash/restore, star).
        val target = state.apps.filesInCurrentFolder().firstOrNull { it.name == "Notes.txt" }
        if (target != null) {
            state.apps.toggleFileSelection(target.id)
            println("B10 after select Notes.txt: selection=${state.apps.selectedFileIds} canTrash=${state.apps.canTrashSelection()}")
            println("B10 trash: ${state.apps.trashSelectedFiles()} trashed=${state.apps.trashedFiles().map { it.name }}")
            println("B10 restore: ${state.apps.restoreTrashedFiles()} files=${state.apps.filesInCurrentFolder().map { it.name }}")
            state.apps.toggleFileStar(target.id)
            println("B10 star toggled: starred=${state.apps.fileById(target.id)?.starred}")
        }

        // B11. Folder navigation.
        val downloads = state.apps.fileRoots.firstOrNull { it.id == "downloads" }
        if (downloads != null) {
            state.apps.openFileFolder(downloads.id)
            println("B11 opened downloads: folder=${state.apps.currentFileFolderId} files=${state.apps.filesInCurrentFolder().map { it.name }}")
            println("B11 back to root: ${state.apps.backToFileRoot()} folder=${state.apps.currentFileFolderId}")
        }

        // B12. Grid/list toggle + overflow affordances on the ported browse surface.
        state.openApp("files")
        frame()
        println("B12 view-mode toggle present: ${probe("Grid view") || probe("List view")}")
        println("B12 sort-by present: ${probe("Sort by")}")
        println("B12 search present: ${probe("Search")}")
        runCatching { tapLabel("More options") }
        repeat(3) { frame() }
        for (label in listOf("New folder", "Sort by", "Show hidden files")) {
            println("B12 overflow item '$label' present: ${probe(label)}")
        }
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B12_overflow.png"))
    }

    println("== files audit complete: captures in ${dir.absolutePath} ==")
}
