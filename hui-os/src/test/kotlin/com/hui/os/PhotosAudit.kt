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
 * Audit harness for Photos (Step 0 pre-port; post-port scenarios verify the
 * Gallery-structured grid/viewer/favorite/trash flows).
 * Drives HuiPhoneRoot through HuiHeadlessHost; captures under build/photos-audit/.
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
    val dir = File("build/photos-audit").apply { mkdirs() }
    println("== Photos Step 0 audit ==")

    capture(dir, "A_grid", phone().apply { openApp("photos") })
    capture(dir, "A_detail", phone().apply { openApp("photos"); apps.selectedPhoto = 1 })
    capture(dir, "A_dark", phone().apply { system.darkTheme = true; openApp("photos") })
    capture(dir, "A_font20", phone().apply { system.fontScale = 2f; openApp("photos") }, config)
    capture(dir, "A_landscape", phone().apply { openApp("photos") }, config.copy(isLandscape = true))

    val state = phone()
    state.openApp("photos")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, state)
    }.use { host ->
        var time = 5_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        fun tap(at: Offset) { host.sendTouchDown(at.x, at.y); frame(); host.sendTouchUp(at.x, at.y); repeat(3) { frame() } }
        fun tapLabel(label: String) = host.centerOfLabel(label).let { tap(it) }
        fun probe(label: String) = runCatching { host.centerOfLabel(label) }.isSuccess
        frame()

        // B1. Tap a grid cell -> viewer.
        runCatching { tapLabel("Morning light") }
        repeat(3) { frame() }
        println("B1 after tapping Morning light: selected=${state.apps.selectedPhoto}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B1_viewer_tap.png"))

        // B2. Back returns to grid.
        state.apps.back("photos")
        println("B2 after back: selected=${state.apps.selectedPhoto}")

        // B3. Delete from viewer (state-level count check after UI tap).
        state.apps.selectedPhoto = 1
        frame()
        runCatching { tapLabel("Delete from preview gallery") }
        repeat(3) { frame() }
        println("B3 after delete tap: photos=${state.apps.photos.map { it.id }} selected=${state.apps.selectedPhoto}")

        // B4. Camera capture lands in the library.
        val before = state.apps.photos.size
        state.apps.takePhoto()
        println("B4 takePhoto: $before -> ${state.apps.photos.size} first=${state.apps.photos.firstOrNull()?.title}")

        // B5. Affordance probes on grid + viewer.
        frame()
        for (label in listOf("Search", "Favorites", "Trash", "Share", "Edit", "Delete", "Details", "Add to favorites")) {
            println("B5 grid affordance '$label' present: ${probe(label)}")
        }
        state.apps.selectedPhoto = state.apps.photos.firstOrNull()?.id
        frame()
        for (label in listOf("Share", "Edit", "Lens", "Delete", "Favorite", "More options")) {
            println("B5 viewer affordance '$label' present: ${probe(label)}")
        }

        // B6. Persistence: fresh state resets to the three seeded photos.
        val fresh = phone()
        println("B6 fresh photos=${fresh.apps.photos.map { it.id }} (session captures/deletes lost)")

        // ---- Post-port scenarios ----
        // B7. Sections + search state.
        println("B7 sections=${state.apps.photoSections().map { it.first to it.second.size }}")
        state.apps.photoSearch = "morning"
        println("B7 search 'morning': ${state.apps.visiblePhotos().map { it.title }}")
        state.apps.photoSearch = ""

        // B8. Favorite toggle (state + persistence round-trip).
        val favId = state.apps.photos.firstOrNull()?.id
        if (favId != null) {
            state.apps.togglePhotoFavorite(favId)
            val favProps = com.hui.apps.PhotosPreferences.snapshot(state.apps)
            val favFresh = phone()
            com.hui.apps.PhotosPreferences.restore(favFresh.apps, favProps)
            println("B8 favorite=$favId -> ${state.apps.photos.first { it.id == favId }.favorite}, restored=${favFresh.apps.photos.firstOrNull { it.id == favId }?.favorite}")
            println("B8 favorites mode: ${state.apps.visiblePhotos().map { it.title }}")
            state.apps.photoMode = "Favorites"
            println("B8 favorites mode (after switch): ${state.apps.visiblePhotos().map { it.title }}")
            state.apps.photoMode = "Photos"
        }

        // B9. Trash flow: trash -> trash mode -> restore.
        val trashId = state.apps.photos.firstOrNull { it.id != favId }?.id ?: favId
        if (trashId != null) {
            state.apps.trashPhoto(trashId)
            println("B9 after trash: inPhotos=${state.apps.visiblePhotos().any { it.id == trashId }} inTrash=${state.apps.trashedPhotos().any { it.id == trashId }} msg=${state.apps.photoMessage}")
            println("B9 undo: ${state.apps.undoTrashPhoto()} back=${state.apps.photos.firstOrNull { it.id == trashId }?.trashed}")
            state.apps.trashPhoto(trashId)
            state.apps.restorePhoto(trashId)
            println("B9 restore: trashed=${state.apps.photos.firstOrNull { it.id == trashId }?.trashed}")
        }

        // B10. Viewer affordances on the ported surface (paging is by swipe drag).
        state.openApp("photos")
        state.apps.selectedPhoto = state.apps.visiblePhotos().getOrNull(1)?.id ?: state.apps.photos.firstOrNull()?.id
        frame()
        for (label in listOf("Share", "Edit", "Lens", "Delete", "Favorite", "More options")) {
            println("B10 viewer affordance '$label' present: ${probe(label)}")
        }
        runCatching { tapLabel("More options") }
        repeat(3) { frame() }
        println("B10 viewer affordance 'Details' (menu) present: ${probe("Details")}")
        state.apps.back("photos")
        frame()
        for (label in listOf("Search", "Favorites", "Trash")) {
            println("B10 grid affordance '$label' present: ${probe(label)}")
        }

    }

    println("== photos audit complete: captures in ${dir.absolutePath} ==")
}
