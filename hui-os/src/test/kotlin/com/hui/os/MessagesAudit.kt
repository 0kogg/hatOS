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
 * Audit harness for Messages (Step 0 pre-port; post-port scenarios B13+ verify
 * the management/compose flows and mark BUG-049.. superseded).
 * Drives HuiPhoneRoot through HuiHeadlessHost; captures under build/messages-audit/.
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
    val dir = File("build/messages-audit").apply { mkdirs() }
    println("== Messages Step 0 audit ==")

    capture(dir, "A_list", phone().apply { openApp("messages") })
    capture(dir, "A_thread", phone().apply { openApp("messages"); apps.openConversation("alex") })
    capture(dir, "A_compose", phone().apply { openApp("messages"); apps.composing = true })
    capture(dir, "A_search_filtered", phone().apply { openApp("messages"); apps.messageSearch = "photos" })
    capture(dir, "A_search_empty", phone().apply { openApp("messages"); apps.messageSearch = "zzzz" })
    capture(dir, "A_dark", phone().apply { system.darkTheme = true; openApp("messages") })
    capture(dir, "A_font20", phone().apply { system.fontScale = 2f; openApp("messages") }, config)
    capture(dir, "A_landscape", phone().apply { openApp("messages") }, config.copy(isLandscape = true))

    val state = phone()
    state.openApp("messages")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, state)
    }.use { host ->
        var time = 5_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        fun tap(at: Offset) { host.sendTouchDown(at.x, at.y); frame(); host.sendTouchUp(at.x, at.y); repeat(3) { frame() } }
        fun tapLabel(label: String) = host.centerOfLabel(label).let { tap(it) }
        frame()

        // B1. Tap a conversation row -> thread.
        runCatching { tapLabel("Alex Morgan") }
        repeat(3) { frame() }
        println("B1 after tapping Alex Morgan row: conversation=${state.apps.conversationId}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B1_thread_tap.png"))

        // B2. Back returns to list.
        state.apps.back("messages")
        println("B2 after back: conversation=${state.apps.conversationId}")

        // B3. Search filter (field input via state; headless has no IME).
        state.apps.messageSearch = "photo"
        frame()
        println("B3 query='photo' matches=${state.apps.matchingConversations.map { it.id }}")
        state.apps.messageSearch = "alex"
        println("B3 query='alex' matches=${state.apps.matchingConversations.map { it.id }}")

        // B4. Send flow: open thread, set draft, tap Send.
        state.apps.messageSearch = ""
        state.apps.openConversation("sam")
        frame()
        state.apps.messageDraft = "Hello from audit"
        frame()
        runCatching { tapLabel("Send Message") }
        repeat(3) { frame() }
        val sam = state.apps.conversations.first { it.id == "sam" }
        println("B4 after Send tap: last='${sam.messages.lastOrNull()?.text}' fromMe=${sam.messages.lastOrNull()?.fromMe} draft='${state.apps.messageDraft}' order=${state.apps.conversations.map { it.id }}")

        // B5. Empty send is rejected by state.
        state.apps.messageDraft = "   "
        println("B5 sendMessage(blank)=${state.apps.sendMessage()} draftKept='${state.apps.messageDraft}'")

        // B6. Receive: appends message + notification.
        state.apps.receiveMessage("sam", "Incoming from audit")
        val before = state.system.notifications.size
        println("B6 after receive: samLast='${state.apps.conversations.first { it.id == "sam" }.messages.last().text}' notifications=$before titles=${state.system.notifications.map { it.title }}")

        // B7. Compose to existing number reuses, new number creates.
        println("B7 composeTo(existing +1 555 0101)=${state.apps.composeTo("+1 555 0101")} conversation=${state.apps.conversationId} count=${state.apps.conversations.size}")
        println("B7 composeTo(new +1 555 0199)=${state.apps.composeTo("+1 555 0199")} conversation=${state.apps.conversationId} count=${state.apps.conversations.size}")
        println("B7 composeTo(blank)=${state.apps.composeTo("  ")}")

        // B8. Reaction toggle.
        state.apps.openConversation("alex")
        frame()
        state.apps.reactToMessage("alex", 0, "👍")
        println("B8 after react: reaction=${state.apps.conversations.first { it.id == "alex" }.messages[0].reaction}")
        state.apps.reactToMessage("alex", 0, "👍")
        println("B8 after react again (toggle off?): reaction=${state.apps.conversations.first { it.id == "alex" }.messages[0].reaction}")

        // B9. Attachment-only send.
        state.apps.openConversation("sam")
        state.apps.messageAttachment = state.apps.photos.firstOrNull()
        state.apps.messageDraft = ""
        println("B9 sendMessage(attachment only)=${state.apps.sendMessage()} lastAttachment=${state.apps.conversations.first { it.id == "sam" }.messages.lastOrNull()?.attachment?.title}")

        // B10. Persistence: MessagesPreferences round-trip restores into a fresh state.
        val props = com.hui.apps.MessagesPreferences.snapshot(state.apps)
        val fresh = phone()
        com.hui.apps.MessagesPreferences.restore(fresh.apps, props)
        println("B10 restored conversations=" + fresh.apps.conversations.map { it.id + ":" + it.messages.size })

        // B11. Affordance probes (stock Messages surfaces, ported).
        // Clear the B6 heads-up banner, which covers the thread header in captures.
        state.system.clearNotifications()
        state.apps.openConversation("alex")
        frame()
        for (label in listOf("Make a call", "More options", "Add an attachment", "Emoji")) {
            println("B11 thread affordance '$label' present: ${runCatching { host.centerOfLabel(label) }.isSuccess}")
        }
        println("B11 non-stock 'Simulate incoming message' present: ${runCatching { host.centerOfLabel("Simulate incoming message") }.isSuccess}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B11_thread_ported.png"))
        // Overflow menu items.
        runCatching { tapLabel("More options") }
        repeat(3) { frame() }
        for (label in listOf("Details", "Archive", "Turn off notifications", "Block", "Delete")) {
            println("B11 overflow item '$label' present: ${runCatching { host.centerOfLabel(label) }.isSuccess}")
        }
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B11_overflow.png"))
        // Details screen via overflow.
        runCatching { tapLabel("Details") }
        repeat(3) { frame() }
        println("B11 details open: show=${state.apps.showConversationDetails} peopleOptions=${runCatching { host.centerOfLabel("People & options") }.isSuccess}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "B11_details.png"))
        state.apps.back("messages")
        state.apps.back("messages")
        frame()
        for (label in listOf("Archived", "Start new conversation")) {
            println("B11 list affordance '$label' present: ${runCatching { host.centerOfLabel(label) }.isSuccess}")
        }

        // B12. Ordering: sending in the older thread moves it to the top.
        state.apps.openConversation("sam")
        state.apps.messageDraft = "order check"
        state.apps.sendMessage()
        println("B12 order after sending in sam thread: ${state.apps.conversations.map { it.id }}")

        // B13. Management state machine (archive/mute/block/delete/undo/unread).
        val alex = state.apps.conversations.first { it.id == "alex" }
        state.apps.setConversationMuted("alex", true)
        println("B13 mute: muted=${state.apps.conversations.first { it.id == "alex" }.muted} msg=${state.apps.messagesMessage}")
        state.apps.archiveConversation("alex")
        println("B13 archive: archived=${state.apps.conversations.first { it.id == "alex" }.archived} inMain=${state.apps.matchingConversations.any { it.id == "alex" }} msg=${state.apps.messagesMessage}")
        state.apps.unarchiveConversation("alex")
        println("B13 unarchive: archived=${state.apps.conversations.first { it.id == "alex" }.archived}")
        state.apps.blockConversation("alex")
        val blockedAlex = state.apps.conversations.first { it.id == "alex" }
        println("B13 block: blocked=${blockedAlex.blocked} archived=${blockedAlex.archived} msg=${state.apps.messagesMessage}")
        state.apps.unblockConversation("alex")
        println("B13 unblock: blocked=${state.apps.conversations.first { it.id == "alex" }.blocked}")
        val countBefore = state.apps.conversations.size
        state.apps.deleteConversation("alex")
        println("B13 delete: count $countBefore->${state.apps.conversations.size} msg=${state.apps.messagesMessage} canUndo=${state.apps.canUndoConversationDelete()}")
        println("B13 undo delete: ${state.apps.undoDeleteConversation()} present=${state.apps.conversations.any { it.id == "alex" }}")
        state.apps.markConversationUnread("sam")
        println("B13 mark unread: samUnread=${state.apps.conversations.first { it.id == "sam" }.unread}")
        state.apps.openConversation("sam")
        println("B13 open clears unread: samUnread=${state.apps.conversations.first { it.id == "sam" }.unread}")

        // B14. Compose suggestions + group start.
        state.apps.conversationId = null
        state.apps.beginCompose()
        state.apps.newRecipient = "ta"
        frame()
        println("B14 suggestions for 'ta': ${state.apps.composeSuggestions().map { it.name }}")
        state.apps.newRecipient = ""
        state.apps.toggleComposeRecipient("alex")
        state.apps.toggleComposeRecipient("sam")
        println("B14 start group: ${state.apps.startComposedConversation()} conversation=${state.apps.conversationId} name=${state.apps.conversations.firstOrNull { it.id == state.apps.conversationId }?.name}")

        // B15. Emoji picker inserts into the draft.
        state.apps.openConversation("alex")
        state.apps.messageDraft = "hi"
        state.apps.showEmojiPicker = true
        frame()
        runCatching { tapLabel("😀") }
        println("B15 draft after emoji tap: '${state.apps.messageDraft}'")
        state.apps.showEmojiPicker = false
    }

    println("== messages audit complete: captures in ${dir.absolutePath} ==")
}
