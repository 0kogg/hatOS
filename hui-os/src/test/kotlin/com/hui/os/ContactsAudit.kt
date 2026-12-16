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
 * Step 0 audit harness for the pre-existing Contacts app (report only, bug team owns fixes).
 * Drives HuiPhoneRoot through HuiHeadlessHost; captures under build/contacts-audit/.
 * Re-run after the port to mark BUG-043.. superseded.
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
    val dir = File("build/contacts-audit").apply { mkdirs() }
    println("== Contacts Step 0 audit ==")

    capture(dir, "A_list", phone().apply { openApp("contacts") })
    capture(dir, "A_detail", phone().apply { openApp("contacts"); apps.selectedContact = "taylor" })
    capture(dir, "A_search_filtered", phone().apply { openApp("contacts"); apps.contactQuery = "alex" })
    capture(dir, "A_search_empty", phone().apply { openApp("contacts"); apps.contactQuery = "zzzz" })
    capture(dir, "A_dark", phone().apply { system.darkTheme = true; openApp("contacts") })
    capture(dir, "A_font20", phone().apply { system.fontScale = 2f; openApp("contacts") }, config)
    capture(dir, "A_landscape", phone().apply { openApp("contacts") }, config.copy(isLandscape = true))

    val state = phone()
    state.openApp("contacts")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, state)
    }.use { host ->
        var time = 5_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        fun tap(at: Offset) { host.sendTouchDown(at.x, at.y); frame(); host.sendTouchUp(at.x, at.y); repeat(3) { frame() } }
        fun tapLabel(label: String) = host.centerOfLabel(label).let { tap(it) }
        frame()

        // B1. Tap a contact row -> detail.
        runCatching { tapLabel("Taylor Chen") }
        repeat(3) { frame() }
        println("B1 after tapping Taylor Chen: selected=${state.apps.selectedContact}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B1_detail_tap.png"))

        // B2. Back returns to list.
        state.apps.back("contacts")
        println("B2 after back: selected=${state.apps.selectedContact}")

        // B3. Search via AppsState.searchContacts (field input via state; headless has no IME).
        state.apps.contactQuery = "sam"
        frame()
        val visible = state.apps.searchContacts()
        println("B3 query='sam' visible=${visible.map { it.name }}")
        state.apps.contactQuery = "5501"
        println("B3 query='5501' (digit fragment across groups): visible=${state.apps.searchContacts().map { it.name }}")
        state.apps.contactQuery = "726"
        println("B3 query='726' (T9 for 'Sam'): visible=${state.apps.searchContacts().map { it.name }}")
        state.apps.contactQuery = "9958"
        println("B3 query='9958': visible=${state.apps.searchContacts().map { it.name }}")

        // B4. Call linking from detail.
        state.apps.contactQuery = ""
        state.apps.selectedContact = "alex"
        frame()
        println("B4 tap target for 'Call': ${runCatching { host.centerOfLabel("Call") }.getOrNull()} / 'Call mobile': ${runCatching { host.centerOfLabel("Call mobile") }.getOrNull()}")
        runCatching { tapLabel("Call mobile") }
        repeat(3) { frame() }
        println("B4 after Call tap: call=${state.apps.call?.number} activeApp=${state.launcher.activeApp?.id}")
        state.apps.endCall()
        // B5. Message linking.
        state.openApp("contacts")
        state.apps.selectedContact = "sam"
        frame()
        // Icon button carries "Send message"; the visible "Message" text sits below it (not clickable).
        runCatching { tapLabel("Send message") }
        repeat(3) { frame() }
        println("B5 after Message tap: conversation=${state.apps.conversationId} activeApp=${state.launcher.activeApp?.id}")

        // B6. Persistence: ContactsPreferences round-trip restores edits into a fresh state.
        state.apps.toggleFavorite("taylor")
        val props = com.hui.apps.ContactsPreferences.snapshot(state.apps)
        val fresh = phone()
        com.hui.apps.ContactsPreferences.restore(fresh.apps, props)
        println("B6 restored contacts=" + fresh.apps.contacts.map { it.id + ":fav=" + it.favorite })

        // B7. Affordance probes (labels that must exist on detail/list in AOSP Contacts).
        state.apps.selectedContact = "alex"
        state.openApp("contacts")
        frame()
        // Alex is a favorite -> semantics "Remove from favorites".
        for (label in listOf("Edit", "Delete", "Share", "Remove from favorites", "Video chat", "Email")) {
            println("B7 detail affordance '$label' present: ${runCatching { host.centerOfLabel(label) }.isSuccess}")
        }
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B7_detail_ported.png"))

        // B8. Favorite toggle from detail.
        runCatching { tapLabel("Remove from favorites") }
        repeat(3) { frame() }
        println("B8 after Remove-from-favorites tap: alexFav=${state.apps.contactById("alex")?.favorite} message=${state.apps.contactMessage}")

        // B9. Editor: create flows through UI tap on the list FAB, save via state fields.
        state.apps.selectedContact = null
        state.apps.contactMessage = null
        frame()
        runCatching { tapLabel("Create new contact") }
        repeat(3) { frame() }
        println("B9 editor open: show=${state.apps.showContactEditor} titleNew=${runCatching { host.centerOfLabel("Create new contact") }.isSuccess}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B9_editor_new.png"))
        state.apps.contactEditorName = "Jamie Park"
        state.apps.contactEditorNumber = "+1 555 0142"
        state.apps.contactEditorEmail = "jamie.park@example.com"
        frame()
        println("B9 save valid: ${state.apps.saveContactFromEditor()} contacts=${state.apps.contacts.map { it.name }} selected=${state.apps.selectedContact} msg=${state.apps.contactMessage}")
        // Invalid save keeps the editor open.
        state.openApp("contacts")
        state.apps.openContactEditor(null)
        state.apps.contactEditorName = ""
        state.apps.contactEditorNumber = "555"
        println("B9 save invalid (no name): ${state.apps.saveContactFromEditor()} stillOpen=${state.apps.showContactEditor} error=${state.apps.contactEditorError} dirty=${state.apps.contactEditorDirty()}")
        state.apps.closeContactEditor()

        // B10. Delete + Undo.
        val jamieId = state.apps.contacts.firstOrNull { it.name == "Jamie Park" }?.id
        if (jamieId != null) {
            state.apps.selectedContact = jamieId
            frame()
            runCatching { tapLabel("Delete") }
            repeat(3) { frame() }
            ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B10_delete_dialog.png"))
            val dialogDelete = runCatching { host.centerOfLabel("Delete this contact?") }.isSuccess
            println("B10 delete dialog shown: $dialogDelete")
            state.apps.deleteContact(jamieId)
            state.apps.selectedContact = null
            frame()
            println("B10 after delete: present=${state.apps.contactById(jamieId) != null} msg=${state.apps.contactMessage} canUndo=${state.apps.canUndoContactDelete()}")
            println("B10 undo: ${state.apps.undoDeleteContact()} present=${state.apps.contactById(jamieId) != null}")
        }

        // B11. Clear-search affordance on the list.
        state.apps.contactQuery = "alex"
        frame()
        println("B11 clear-search present: ${runCatching { host.centerOfLabel("Clear search") }.isSuccess}")
        state.apps.contactQuery = ""
    }

    println("== contacts audit complete: captures in ${dir.absolutePath} ==")
}
