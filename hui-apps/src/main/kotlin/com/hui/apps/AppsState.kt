package com.hui.apps

import androidx.compose.runtime.*
import kotlin.math.*
import java.time.LocalDateTime
import java.time.LocalDate

data class AppNotice(val id: String, val appId: String, val title: String, val text: String)
data class Contact(
    val id: String, val name: String, val number: String, val favorite: Boolean = false,
    val phoneType: String = "Mobile", val email: String = "", val address: String = "", val notes: String = "",
)
data class Message(val text: String, val fromMe: Boolean, val time: String = "9:41",
    val attachment: PreviewPhoto? = null, val reaction: String? = null, val timestampMillis: Long = 0L)
data class Conversation(
    val id: String, val name: String, val number: String, val messages: List<Message>,
    val archived: Boolean = false, val muted: Boolean = false, val blocked: Boolean = false,
    val unread: Boolean = false, val lastActivityMillis: Long = 0L, val unreadCount: Int = 0,
)
data class CallEntry(
    val number: String, val label: String, val outcome: String = "Outgoing",
    val timestampMillis: Long = 0L, val durationSeconds: Int = 0,
)
data class PreviewCall(
    val number: String, val connected: Boolean = false, val muted: Boolean = false,
    val speaker: Boolean = false, val incoming: Boolean = false, val held: Boolean = false,
    val connectAtNanos: Long = 0L, val connectedAtNanos: Long? = null,
)
data class Alarm(
    val id: Int, val hour: Int, val minute: Int, val enabled: Boolean = true, val label: String = "Alarm",
    val days: Set<Int> = emptySet(), val vibrate: Boolean = true,
    val ringtone: String = "Pixel Sound (preview)", val snoozeMinutes: Int = 10,
)

/** One countdown timer (epoch-millis based so it survives snapshot/restore). */
class TimerEntryState(val id: Int, durationMillisIn: Long) {
    var durationMillis by mutableStateOf(durationMillisIn)
    var remainingMillis by mutableStateOf(durationMillisIn)
    var endAtEpochMillis by mutableStateOf<Long?>(null)
    var running by mutableStateOf(false)
    var finished by mutableStateOf(false)
}

data class WorldCityState(val label: String, val zoneId: String)

/** DocumentsUI sort dimensions (sort_dimension_* strings). */
enum class FileSort(val label: String) {
    NameAsc("File name (A to Z)"), NameDesc("File name (Z to A)"),
    TypeAsc("Type (A to Z)"), TypeDesc("Type (Z to A)"),
    SizeAsc("Size (smallest first)"), SizeDesc("Size (largest first)"),
    DateAsc("Modified (oldest first)"), DateDesc("Modified (newest first)"),
}

/** A DocumentsUI root (drawer/sidebar entry). */
data class FileRoot(val id: String, val label: String, val icon: String)

/** One file or folder in the preview file model (name/type/size/date/starred/trashed). */
data class FileEntry(
    val id: String, val name: String, val isFolder: Boolean = false,
    /** Owning root id or parent folder entry id. */
    val folderId: String, val sizeBytes: Long = 0L, val modifiedMillis: Long = 0L,
    val mimeType: String = "text/plain", val starred: Boolean = false,
    val trashed: Boolean = false, val hidden: Boolean = false, val photoId: Int? = null,
)
data class PreviewPhoto(val id: Int, val title: String, val palette: Int,
    val zoom: Float = 1f, val mirrored: Boolean = false, val aspectRatio: Float = 3f / 4f,
    val favorite: Boolean = false, val trashed: Boolean = false,
    val createdMillis: Long = 0L, val location: String = "", val sizeBytes: Long = 2_400_000L)

class AppsState(private val notify: (AppNotice) -> Unit = {}) {
    val contacts = mutableStateListOf(
        Contact("alex", "Alex Morgan", "+1 555 0101", true, "Mobile", "alex.morgan@example.com", "1 Market Street, San Francisco", "Design review buddy"),
        Contact("sam", "Sam Rivera", "+1 555 0102", true, "Mobile", "sam.rivera@example.com", "", ""),
        Contact("taylor", "Taylor Chen", "+1 555 0103", phoneType = "Work", email = "taylor.chen@example.com", address = "22 Pine Street, Seattle", notes = "Prefers morning calls"),
    )
    val conversations = mutableStateListOf(
        Conversation("alex", "Alex Morgan", "+1 555 0101", listOf(Message("Hey! How's your day going?", false), Message("Good! See you this evening.", true), Message("Are we still meeting at 6?", false)), unread = true, lastActivityMillis = 3_000L, unreadCount = 1),
        Conversation("sam", "Sam Rivera", "+1 555 0102", listOf(Message("I sent over the photos.", false)), lastActivityMillis = 2_000L),
    )
    var conversationId by mutableStateOf<String?>(null)
    var messageDraft by mutableStateOf("")
    var messageAttachment by mutableStateOf<PreviewPhoto?>(null)
    var messageSearch by mutableStateOf("")
    var newRecipient by mutableStateOf("")
    var composing by mutableStateOf(false)
    /** Per-thread composer drafts, preserved when backing out of a thread. */
    val messageDrafts = mutableStateMapOf<String, String>()
    var showingArchived by mutableStateOf(false)
    var showConversationDetails by mutableStateOf(false)
    var showEmojiPicker by mutableStateOf(false)
    /** Transient snackbar-style message (archived/blocked/deleted results) with optional Undo. */
    var messagesMessage by mutableStateOf<String?>(null)
    private var lastDeletedConversation: Pair<Conversation, Int>? = null
    /** Contact ids staged as recipients in the compose screen (chips). */
    val selectedComposeIds = mutableStateListOf<String>()
    var dialedNumber by mutableStateOf("")
    var call by mutableStateOf<PreviewCall?>(null)
    private var ringingUntil = 0L
    val callHistory = mutableStateListOf<CallEntry>()
    var phoneTab by mutableStateOf("Keypad")
    var clockTab by mutableStateOf("Alarm")
    var bedtimeEnabled by mutableStateOf(false)
    var bedtimeDraft by mutableStateOf("22:30")
    var wakeDraft by mutableStateOf("07:00")
    var bedtimeSchedule by mutableStateOf<Pair<java.time.LocalTime, java.time.LocalTime>?>(null)
        private set
    var bedtimeError by mutableStateOf(false)
        private set
    private var lastBedtimeNotice: LocalDate? = null
    var clockTime by mutableStateOf("09:41")
    var clockDate by mutableStateOf("Monday, December 14")
    /** Full shared-clock instant (set by PhoneState.updateClock; honors manual-clock override). */
    var clockNow by mutableStateOf(LocalDateTime.of(2026, 12, 14, 9, 41))
    private val firedAlarms = mutableSetOf<Pair<Int, LocalDate>>()
    val alarms = mutableStateListOf(Alarm(1, 7, 0, label = "Good morning"), Alarm(2, 8, 30, false, "Weekend"))
    var alarmHour by mutableStateOf("7")
    var alarmMinute by mutableStateOf("00")
    var stopwatchRunning by mutableStateOf(false)
        private set
    var stopwatchMillis by mutableStateOf(0L)
        private set
    private var stopwatchBase = 0L
    private var stopwatchStarted = 0L
    val laps = mutableStateListOf<Long>()
    val timers = mutableStateListOf<TimerEntryState>()
    private var nextTimerId = 1
    val worldCities = mutableStateListOf(
        WorldCityState("Ho Chi Minh City", "Asia/Ho_Chi_Minh"),
        WorldCityState("Tokyo", "Asia/Tokyo"),
        WorldCityState("London", "Europe/London"),
        WorldCityState("New York", "America/New_York"),
    )
    var showCityPicker by mutableStateOf(false)
        private set
    fun setCityPicker(show: Boolean) { showCityPicker = show }
    var firingAlarmId by mutableStateOf<Int?>(null)
        private set
    private val snoozedUntil = mutableMapOf<Int, Long>()
    private var snoozeNoticeShown = mutableSetOf<Int>()
    var showAlarmEditor by mutableStateOf(false)
    var editingAlarmId by mutableStateOf<Int?>(null)
    var alarmEditorError by mutableStateOf<String?>(null)
    fun firingAlarm(): Alarm? = alarms.firstOrNull { it.id == firingAlarmId }
    var cameraMode by mutableStateOf("Photo")
    var cameraZoom by mutableStateOf(1f)
    var cameraFlash by mutableStateOf(false)
    /** Flash mode tri-state (pref_camera_flashmode_entry_*): Off / Auto / On. */
    var cameraFlashMode by mutableStateOf("Off")
    var cameraHdr by mutableStateOf(false)
    var cameraFront by mutableStateOf(false)
    var cameraRatio by mutableStateOf("4:3")
    var cameraGrid by mutableStateOf(false)
    var cameraTimerSeconds by mutableStateOf(0)
    /** All capture modes offered by the mode selector row. */
    val cameraModes = listOf("Photo", "Portrait", "Night Sight", "Panorama", "Video", "Slow Motion", "Timelapse")
    /** True when the current mode captures stills (vs recording video). */
    fun cameraIsVideoMode() = cameraMode in listOf("Video", "Slow Motion", "Timelapse")
    /** HDR/Night processing availability on this preview device (still modes only). */
    fun cameraNightAvailable() = !cameraIsVideoMode()
    var recordingElapsedMillis by mutableStateOf(0L)
        private set
    var showCameraSettings by mutableStateOf(false)
    private var recordingStartedAt = 0L
    fun setFlashMode(mode: String) {
        cameraFlashMode = mode
        cameraFlash = mode != "Off"
    }
    fun cycleFlashMode() {
        setFlashMode(when (cameraFlashMode) { "Off" -> "Auto"; "Auto" -> "On"; else -> "Off" })
    }
    var cameraCountdown by mutableStateOf(0)
        private set
    private var cameraDeadline = 0L
    val cameraAspectRatio get() = when (cameraRatio) { "16:9" -> 9f / 16f; "1:1" -> 1f; "Full" -> 1080f / 2424f; else -> 3f / 4f }
    var recording by mutableStateOf(false)
    val photos = mutableStateListOf(
        PreviewPhoto(1, "Morning light", 0, createdMillis = 1_766_000_000_000L, location = "Ho Chi Minh City"),
        PreviewPhoto(2, "Quiet coast", 1, createdMillis = 1_765_700_000_000L, location = "Vung Tau"),
        PreviewPhoto(3, "Blue hour", 2, createdMillis = 1_765_200_000_000L, location = "Da Lat"),
    )
    var selectedPhoto by mutableStateOf<Int?>(null)
    // Photos browse state (Gallery2 modes adapted: Photos / Favorites / Trash).
    var photoMode by mutableStateOf("Photos")
    var photoSearch by mutableStateOf("")
    val selectedPhotoIds = mutableStateListOf<Int>()
    var photoMessage by mutableStateOf<String?>(null)
    private var lastTrashedPhoto: Pair<PreviewPhoto, Int>? = null
    /** Currently opened file entry id (detail/info page), or null. */
    var selectedFile by mutableStateOf<String?>(null)
    // Files (DocumentsUI) model + browse state.
    val fileRoots = listOf(
        FileRoot("recent", "Recent", "history"),
        FileRoot("images", "Images", "image"),
        FileRoot("audio", "Audio", "music_note"),
        FileRoot("videos", "Videos", "movie"),
        FileRoot("documents", "Documents", "description"),
        FileRoot("downloads", "Downloads", "download"),
        FileRoot("trash", "Trash", "delete"),
    )
    val files = mutableStateListOf(
        FileEntry("notes", "Notes.txt", folderId = "documents", sizeBytes = 1_240L, modifiedMillis = 1_733_500_000_000L, starred = true),
        FileEntry("ideas", "Ideas.txt", folderId = "documents", sizeBytes = 860L, modifiedMillis = 1_733_100_000_000L),
        FileEntry("tax", "Tax return 2025.pdf", folderId = "documents", sizeBytes = 184_320L, modifiedMillis = 1_732_000_000_000L, mimeType = "application/pdf"),
        FileEntry("trips", "Trips", isFolder = true, folderId = "documents", modifiedMillis = 1_731_000_000_000L),
        FileEntry("packing", "packing list.txt", folderId = "trips", sizeBytes = 2_048L, modifiedMillis = 1_731_500_000_000L),
        FileEntry("hidden-note", ".hidden-note.txt", folderId = "documents", sizeBytes = 120L, modifiedMillis = 1_733_900_000_000L, hidden = true),
        FileEntry("invoice", "invoice.pdf", folderId = "downloads", sizeBytes = 96_256L, modifiedMillis = 1_733_800_000_000L, mimeType = "application/pdf"),
        FileEntry("boarding", "boarding-pass.png", folderId = "downloads", sizeBytes = 512_000L, modifiedMillis = 1_733_700_000_000L, mimeType = "image/png", photoId = 2),
        FileEntry("img1", "IMG_0001.jpg", folderId = "images", sizeBytes = 2_400_000L, modifiedMillis = 1_733_950_000_000L, mimeType = "image/jpeg", photoId = 1),
        FileEntry("img2", "IMG_0002.jpg", folderId = "images", sizeBytes = 2_100_000L, modifiedMillis = 1_733_920_000_000L, mimeType = "image/jpeg", photoId = 2),
        FileEntry("img3", "IMG_0003.jpg", folderId = "images", sizeBytes = 2_800_000L, modifiedMillis = 1_733_850_000_000L, mimeType = "image/jpeg", photoId = 3),
        FileEntry("mix", "Morning mix.mp3", folderId = "audio", sizeBytes = 5_400_000L, modifiedMillis = 1_733_600_000_000L, mimeType = "audio/mpeg"),
        FileEntry("memo", "Voice memo 12.m4a", folderId = "audio", sizeBytes = 1_100_000L, modifiedMillis = 1_733_300_000_000L, mimeType = "audio/mp4"),
        FileEntry("screenrec", "Screen recording.mp4", folderId = "videos", sizeBytes = 24_000_000L, modifiedMillis = 1_733_650_000_000L, mimeType = "video/mp4"),
    )
    /** Current root id, or a folder entry id when drilled in. */
    var currentFileFolderId by mutableStateOf("recent")
    var fileSearch by mutableStateOf("")
    var fileSort by mutableStateOf(FileSort.NameAsc)
    var fileGridView by mutableStateOf(false)
    var showHiddenFiles by mutableStateOf(false)
    val selectedFileIds = mutableStateListOf<String>()
    var filesMessage by mutableStateOf<String?>(null)
    var contactQuery by mutableStateOf("")
    var selectedContact by mutableStateOf<String?>(null)
    /** Google Contacts shell state: bottom tab, filter chip, sort direction. */
    var contactTab by mutableStateOf("Contacts")
    var contactFilter by mutableStateOf("All contacts")
    var contactSortDesc by mutableStateOf(false)
    // Contacts editor (AOSP contact_editor_title_new_contact / _existing_contact).
    var showContactEditor by mutableStateOf(false)
    var editingContactId by mutableStateOf<String?>(null)
    var contactEditorName by mutableStateOf("")
    var contactEditorNumber by mutableStateOf("")
    var contactEditorEmail by mutableStateOf("")
    var contactEditorPhoneType by mutableStateOf("Mobile")
    var contactEditorAddress by mutableStateOf("")
    var contactEditorNotes by mutableStateOf("")
    var contactEditorError by mutableStateOf<String?>(null)
    var showContactDiscard by mutableStateOf(false)
    /** Transient snackbar-style message (saved/deleted/shared results) with optional Undo. */
    var contactMessage by mutableStateOf<String?>(null)
    private var lastDeletedContact: Pair<Contact, Int>? = null
    val calculator = CalculatorState()
    private var nextId = 10

    /** Conversations visible in the current list mode (main hides archived/blocked; Archived shows archived). */
    val matchingConversations: List<Conversation> get() {
        val query = messageSearch.trim()
        return conversations.filter { thread ->
            if (showingArchived) thread.archived else (!thread.archived && !thread.blocked)
        }.filter { thread ->
            query.isEmpty() || thread.name.contains(query, ignoreCase = true) || thread.number.contains(query) ||
                thread.messages.any { it.text.contains(query, ignoreCase = true) || it.attachment?.title?.contains(query, ignoreCase = true) == true }
        }
    }

    private fun nowStamp(): Long = System.currentTimeMillis()
    private fun timeLabel(): String = clockNow.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.US))

    /** Moves a thread to the front (newest activity first) and stamps it. */
    private fun touchConversation(index: Int, unread: Boolean? = null) {
        val thread = conversations[index]
        val stamped = thread.copy(
            lastActivityMillis = nowStamp(),
            unread = unread ?: thread.unread,
            unreadCount = when (unread) {
                false -> 0
                true -> thread.unreadCount + 1
                null -> thread.unreadCount
            },
        )
        conversations.removeAt(index)
        conversations.add(0, stamped)
    }

    fun openConversation(id: String) {
        require(conversations.any { it.id == id })
        val index = conversations.indexOfFirst { it.id == id }
        if (index >= 0 && conversations[index].unread) {
            conversations[index] = conversations[index].copy(unread = false, unreadCount = 0)
        }
        conversationId = id
        composing = false
        showConversationDetails = false
        showEmojiPicker = false
        messageDraft = messageDrafts[id] ?: ""
        messageAttachment = null
    }

    fun beginCompose() {
        composing = true
        conversationId = null
        newRecipient = ""
        selectedComposeIds.clear()
    }

    fun composeTo(number: String): Boolean {
        val cleaned = number.trim(); if (cleaned.isEmpty()) return false
        val existing = conversations.firstOrNull {
            !it.archived && !it.blocked && (it.number == cleaned || it.name.equals(cleaned, true))
        }
        val id = existing?.id ?: "thread-${nextId++}"
        if (existing == null) {
            conversations.add(0, Conversation(id, contacts.firstOrNull { it.number == cleaned }?.name ?: cleaned, cleaned, emptyList(), lastActivityMillis = nowStamp()))
        }
        openConversation(id); newRecipient = ""; selectedComposeIds.clear(); return true
    }

    /** Contacts offered as compose suggestions for the current recipient query. */
    fun composeSuggestions(): List<Contact> {
        val query = newRecipient.trim()
        if (query.isEmpty()) return sortedContacts()
        val digits = query.filter { it.isDigit() }
        return sortedContacts().filter { contact ->
            contact.id !in selectedComposeIds &&
                (contact.name.contains(query, true) || contact.email.contains(query, true) ||
                    (digits.isNotEmpty() && contact.number.filter { it.isDigit() }.contains(digits)))
        }
    }

    fun toggleComposeRecipient(contactId: String) {
        if (contactId in selectedComposeIds) selectedComposeIds.remove(contactId) else selectedComposeIds.add(contactId)
    }

    /** Starts the composed conversation: single recipient reuses/opens, multiple create a group thread. */
    fun startComposedConversation(): Boolean {
        val staged = selectedComposeIds.mapNotNull { contactById(it) }
        if (staged.size == 1) return composeTo(staged.single().number)
        if (staged.size > 1) {
            val numbers = staged.map { it.number }
            val existing = conversations.firstOrNull { !it.archived && !it.blocked && it.number == numbers.joinToString(", ") }
            val id = existing?.id ?: "thread-${nextId++}"
            if (existing == null) {
                conversations.add(
                    0,
                    Conversation(
                        id, staged.joinToString(", ") { it.name }, numbers.joinToString(", "),
                        emptyList(), lastActivityMillis = nowStamp(),
                    ),
                )
            }
            openConversation(id)
            newRecipient = ""
            selectedComposeIds.clear()
            return true
        }
        return composeTo(newRecipient)
    }

    fun sendMessage(): Boolean {
        val id = conversationId ?: return false
        val text = messageDraft.trim(); if (text.isEmpty() && messageAttachment == null) return false
        val index = conversations.indexOfFirst { it.id == id }; if (index < 0) return false
        val thread = conversations[index]
        conversations[index] = thread.copy(messages = thread.messages +
            Message(text, true, time = timeLabel(), attachment = messageAttachment, timestampMillis = nowStamp()))
        touchConversation(index, unread = false)
        messageDraft = ""
        messageDrafts.remove(id)
        messageAttachment = null
        return true
    }

    fun archiveConversation(id: String) {
        val index = conversations.indexOfFirst { it.id == id }; if (index < 0) return
        conversations[index] = conversations[index].copy(archived = true)
        if (conversationId == id) { conversationId = null; showConversationDetails = false }
        messagesMessage = "1 archived"
    }

    fun unarchiveConversation(id: String) {
        val index = conversations.indexOfFirst { it.id == id }; if (index < 0) return
        conversations[index] = conversations[index].copy(archived = false)
        messagesMessage = "1 unarchived"
    }

    fun setConversationMuted(id: String, muted: Boolean) {
        val index = conversations.indexOfFirst { it.id == id }; if (index < 0) return
        conversations[index] = conversations[index].copy(muted = muted)
        messagesMessage = if (muted) "Notifications off for this conversation" else "Notifications on for this conversation"
    }

    fun blockConversation(id: String) {
        val index = conversations.indexOfFirst { it.id == id }; if (index < 0) return
        conversations[index] = conversations[index].copy(blocked = true, archived = true)
        if (conversationId == id) { conversationId = null; showConversationDetails = false }
        messagesMessage = "Contact blocked & archived"
    }

    fun unblockConversation(id: String) {
        val index = conversations.indexOfFirst { it.id == id }; if (index < 0) return
        conversations[index] = conversations[index].copy(blocked = false, archived = false)
        messagesMessage = "Contact unblocked & unarchived"
    }

    fun markConversationUnread(id: String) {
        val index = conversations.indexOfFirst { it.id == id }; if (index < 0) return
        conversations[index] = conversations[index].copy(
            unread = true,
            unreadCount = if (conversations[index].unreadCount > 0) conversations[index].unreadCount else 1,
        )
        if (conversationId == id) conversationId = null
    }

    fun deleteConversation(id: String) {
        val index = conversations.indexOfFirst { it.id == id }; if (index < 0) return
        lastDeletedConversation = conversations[index] to index
        conversations.removeAt(index)
        messageDrafts.remove(id)
        if (conversationId == id) { conversationId = null; showConversationDetails = false }
        messagesMessage = "Conversation deleted"
    }

    fun undoDeleteConversation(): Boolean {
        val (thread, index) = lastDeletedConversation ?: return false
        conversations.add(index.coerceIn(0, conversations.size), thread)
        lastDeletedConversation = null
        messagesMessage = null
        return true
    }

    fun canUndoConversationDelete() = lastDeletedConversation != null

    /** Reaction options offered by the long-press reaction picker. */
    val reactionOptions = listOf("👍", "❤️", "😂", "😮", "😢", "😡", "👎")

    fun reactToMessage(threadId: String, index: Int, reaction: String) {
        val threadIndex = conversations.indexOfFirst { it.id == threadId }
        val thread = conversations.getOrNull(threadIndex) ?: return
        val message = thread.messages.getOrNull(index) ?: return
        val messages = thread.messages.toMutableList()
        messages[index] = message.copy(reaction = reaction.takeUnless { it == message.reaction })
        conversations[threadIndex] = thread.copy(messages = messages)
    }
    fun receiveMessage(id: String, text: String) {
        val index = conversations.indexOfFirst { it.id == id }; require(index >= 0)
        val thread = conversations[index]
        conversations[index] = thread.copy(
            messages = thread.messages + Message(text, false, time = timeLabel(), timestampMillis = nowStamp()),
        )
        touchConversation(index, unread = conversationId != id)
        if (!thread.muted) notify(AppNotice("message-$id", "messages", thread.name, text))
    }
    fun replyToNotification(id: String, text: String): Boolean {
        val thread = id.removePrefix("message-").let { if (it == "1") "alex" else it }
        if (conversations.none { it.id == thread } || text.isBlank()) return false
        val index = conversations.indexOfFirst { it.id == thread }
        val current = conversations[index]
        conversations[index] = current.copy(
            messages = current.messages + Message(text.trim(), true, time = timeLabel(), timestampMillis = nowStamp()),
        )
        touchConversation(index, unread = false)
        return true
    }
    var recentsFilter by mutableStateOf("All")
    var recentsQuery by mutableStateOf("")
    val expandedRecents = mutableStateListOf<String>()
    var callElapsedMillis by mutableStateOf(0L)
        private set
    var lastDtmf by mutableStateOf("")

    fun placeCall(number: String = dialedNumber): Boolean {
        if (call != null || number.none { it.isDigit() }) return false
        call = PreviewCall(
            number = number.trim(),
            connectAtNanos = System.nanoTime() + 1_500_000_000L,
        )
        lastDtmf = ""
        callElapsedMillis = 0L
        return true
    }

    /** US-style grouping for display; raw dialed value stays unformatted. */
    fun formatDialedNumber(raw: String = dialedNumber): String {
        val trimmed = raw.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length == 10 && !hasPlus) {
            return "(${digits.substring(0, 3)}) ${digits.substring(3, 6)}-${digits.substring(6)}"
        }
        if (digits.length == 11 && digits.startsWith("1")) {
            return "+1 (${digits.substring(1, 4)}) ${digits.substring(4, 7)}-${digits.substring(7)}"
        }
        return trimmed
    }

    private fun t9Sequence(name: String): String = buildString {
        for (c in name.uppercase()) {
            val digit = when (c) {
                in 'A'..'C' -> '2'; in 'D'..'F' -> '3'; in 'G'..'I' -> '4'
                in 'J'..'L' -> '5'; in 'M'..'O' -> '6'; in 'P'..'S' -> '7'
                in 'T'..'V' -> '8'; in 'W'..'Z' -> '9'
                else -> c
            }
            append(digit)
        }
    }

    /** Smart-dial suggestions: contacts/callers whose name T9 or number matches the typed digits. */
    fun smartDialSuggestions(queryRaw: String = dialedNumber): List<Contact> {
        val query = queryRaw.filter { it.isDigit() }
        if (query.isEmpty()) return emptyList()
        val seen = mutableSetOf<String>()
        val out = mutableListOf<Contact>()
        for (contact in contacts) {
            val numberDigits = contact.number.filter { it.isDigit() }
            if (numberDigits.contains(query) || t9Sequence(contact.name).contains(query)) {
                if (seen.add(contact.number)) out.add(contact)
            }
        }
        for (entry in callHistory) {
            val numberDigits = entry.number.filter { it.isDigit() }
            if ((numberDigits.contains(query) || t9Sequence(entry.label).contains(query)) && seen.add(entry.number)) {
                out.add(Contact("history-${entry.number}", entry.label, entry.number))
            }
        }
        return out.take(5)
    }

    /** Consecutive same-number entries grouped newest-first (AOSP call-log grouping). */
    fun groupedCallLog(): List<Pair<CallEntry, List<CallEntry>>> {
        val filtered = callHistory.filter { entry ->
            (recentsFilter != "Missed" || entry.outcome == "Missed") &&
                (recentsQuery.isBlank() || entry.label.contains(recentsQuery, true) || entry.number.contains(recentsQuery))
        }
        val groups = mutableListOf<Pair<CallEntry, List<CallEntry>>>()
        for (entry in filtered) {
            val last = groups.lastOrNull()
            if (last != null && last.first.number == entry.number) {
                groups[groups.lastIndex] = last.first to (last.second + entry)
            } else {
                groups.add(entry to listOf(entry))
            }
        }
        return groups
    }

    fun deleteCallLogGroup(number: String) {
        callHistory.removeAll { it.number == number }
        expandedRecents.remove(number)
    }
    fun callerName(number: String) = contacts.firstOrNull { it.number == number }?.name ?: number

    /** Contacts in list order (AOSP contact list sorts by display name). */
    fun sortedContacts(): List<Contact> {
        val filtered = if (contactFilter == "Favorites") contacts.filter { it.favorite } else contacts
        val sorted = filtered.sortedBy { it.name.lowercase() }
        return if (contactSortDesc) sorted.reversed() else sorted
    }

    /**
     * Contacts search: name/email text match (case-insensitive), plus digit
     * queries matched against number digits (spaces ignored, so fragments
     * spanning groups match) and T9 name sequences.
     */
    fun searchContacts(queryRaw: String = contactQuery): List<Contact> {
        val query = queryRaw.trim()
        if (query.isEmpty()) return sortedContacts()
        val digits = query.filter { it.isDigit() }
        return sortedContacts().filter { contact ->
            contact.name.contains(query, ignoreCase = true) ||
                contact.email.contains(query, ignoreCase = true) ||
                (digits.isNotEmpty() && (
                    contact.number.filter { it.isDigit() }.contains(digits) ||
                        t9Sequence(contact.name).contains(digits)))
        }
    }

    /** Letter sections for the pinned-header list (AOSP PinnedHeaderListView). */
    fun contactSections(queryRaw: String = contactQuery): List<Pair<Char, List<Contact>>> =
        searchContacts(queryRaw)
            .groupBy { contact -> contact.name.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#' }
            .entries.sortedBy { it.key }.map { it.key to it.value }

    fun contactById(id: String?) = contacts.firstOrNull { it.id == id }

    fun toggleFavorite(id: String): Boolean {
        val index = contacts.indexOfFirst { it.id == id }
        if (index < 0) return false
        val updated = contacts[index].copy(favorite = !contacts[index].favorite)
        contacts[index] = updated
        contactMessage = if (updated.favorite) "Added to favorites" else "Removed from favorites"
        return true
    }

    fun openContactEditor(contactId: String? = null) {
        editingContactId = contactId
        contactEditorError = null
        showContactDiscard = false
        val existing = contactById(contactId)
        contactEditorName = existing?.name ?: ""
        contactEditorNumber = existing?.number ?: ""
        contactEditorEmail = existing?.email ?: ""
        contactEditorPhoneType = existing?.phoneType ?: "Mobile"
        contactEditorAddress = existing?.address ?: ""
        contactEditorNotes = existing?.notes ?: ""
        showContactEditor = true
    }

    fun closeContactEditor() {
        showContactEditor = false
        showContactDiscard = false
        contactEditorError = null
    }

    /** True when editor fields differ from the contact being edited (all blank for a new contact). */
    fun contactEditorDirty(): Boolean {
        val existing = contactById(editingContactId)
        return if (existing != null) {
            contactEditorName != existing.name || contactEditorNumber != existing.number ||
                contactEditorEmail != existing.email || contactEditorPhoneType != existing.phoneType ||
                contactEditorAddress != existing.address || contactEditorNotes != existing.notes
        } else {
            listOf(contactEditorName, contactEditorNumber, contactEditorEmail, contactEditorAddress, contactEditorNotes).any { it.isNotBlank() }
        }
    }

    /**
     * Validates and saves the editor (AOSP `contactSavedToast` / `contactSavedNamedToast`).
     * Name is required and the number must contain a digit; invalid input sets
     * [contactEditorError] and keeps the editor open.
     */
    fun saveContactFromEditor(): Boolean {
        val name = contactEditorName.trim()
        val number = contactEditorNumber.trim()
        if (name.isEmpty() || number.none { it.isDigit() }) {
            contactEditorError = "Error saving contact"
            return false
        }
        contactEditorError = null
        val editingId = editingContactId
        val savedId: String
        if (editingId != null && contactById(editingId) != null) {
            val index = contacts.indexOfFirst { it.id == editingId }
            contacts[index] = contacts[index].copy(
                name = name, number = number, email = contactEditorEmail.trim(),
                phoneType = contactEditorPhoneType, address = contactEditorAddress.trim(),
                notes = contactEditorNotes.trim(),
            )
            savedId = editingId
        } else {
            savedId = "contact-${nextId++}"
            contacts.add(
                Contact(
                    savedId, name, number, phoneType = contactEditorPhoneType,
                    email = contactEditorEmail.trim(), address = contactEditorAddress.trim(),
                    notes = contactEditorNotes.trim(),
                )
            )
        }
        closeContactEditor()
        selectedContact = savedId
        contactMessage = "$name saved"
        return true
    }

    /** Deletes (AOSP `contacts_deleted_one_named_toast`); restorable via [undoDeleteContact]. */
    fun deleteContact(id: String) {
        val index = contacts.indexOfFirst { it.id == id }
        if (index < 0) return
        lastDeletedContact = contacts[index] to index
        val name = contacts[index].name
        contacts.removeAt(index)
        if (selectedContact == id) selectedContact = null
        if (editingContactId == id) closeContactEditor()
        contactMessage = "$name deleted"
    }

    fun undoDeleteContact(): Boolean {
        val (contact, index) = lastDeletedContact ?: return false
        contacts.add(index.coerceIn(0, contacts.size), contact)
        lastDeletedContact = null
        contactMessage = null
        return true
    }

    fun canUndoContactDelete() = lastDeletedContact != null

    /** vCard 3.0 text used by Share (menu_share) on the detail screen. */
    fun shareContactText(contact: Contact): String = buildString {
        appendLine("BEGIN:VCARD")
        appendLine("VERSION:3.0")
        appendLine("FN:${contact.name}")
        appendLine("TEL;TYPE=${contact.phoneType.uppercase()}:${contact.number}")
        if (contact.email.isNotBlank()) appendLine("EMAIL:${contact.email}")
        if (contact.address.isNotBlank()) appendLine("ADR:;;${contact.address};;;;")
        if (contact.notes.isNotBlank()) appendLine("NOTE:${contact.notes}")
        append("END:VCARD")
    }

    // ---- Files (DocumentsUI) ----

    fun fileById(id: String?) = files.firstOrNull { it.id == id }
    fun fileRootById(id: String?) = fileRoots.firstOrNull { it.id == id }

    /** Display title for the current location (root_info_header_* strings). */
    fun currentFileTitle(): String {
        fileRootById(currentFileFolderId)?.let { root ->
            return when (root.id) {
                "recent" -> "Recent files"
                "images" -> "Images"
                "trash" -> "Trash"
                else -> "Files in ${root.label}"
            }
        }
        return fileById(currentFileFolderId)?.name ?: "Files"
    }

    fun recentFiles(): List<FileEntry> = files
        .filter { !it.trashed && (showHiddenFiles || !it.hidden) }
        .sortedByDescending { it.modifiedMillis }

    fun trashedFiles(): List<FileEntry> = files.filter { it.trashed }

    fun entriesInFolder(folderKey: String): List<FileEntry> = files.filter { entry ->
        entry.folderId == folderKey && !entry.trashed && (showHiddenFiles || !entry.hidden)
    }

    fun searchFiles(): List<FileEntry> {
        val query = fileSearch.trim()
        val pool = files.filter { !it.trashed && (showHiddenFiles || !it.hidden) }
        if (query.isEmpty()) return pool
        return pool.filter { it.name.contains(query, ignoreCase = true) }
    }

    fun filesInCurrentFolder(): List<FileEntry> {
        if (fileSearch.isNotBlank()) return searchFiles()
        return when (currentFileFolderId) {
            "recent" -> recentFiles()
            "trash" -> trashedFiles()
            else -> entriesInFolder(currentFileFolderId)
        }
    }

    /** Sort with folders first (DocumentsUI directory ordering), then the chosen dimension. */
    fun sortedFiles(entries: List<FileEntry>): List<FileEntry> {
        val comparator = when (fileSort) {
            FileSort.NameAsc -> compareBy { it.name.lowercase() }
            FileSort.NameDesc -> compareByDescending { it.name.lowercase() }
            FileSort.TypeAsc -> compareBy<FileEntry> { it.mimeType }.thenBy { it.name.lowercase() }
            FileSort.TypeDesc -> compareByDescending<FileEntry> { it.mimeType }.thenBy { it.name.lowercase() }
            FileSort.SizeAsc -> compareBy { it.sizeBytes }
            FileSort.SizeDesc -> compareByDescending { it.sizeBytes }
            FileSort.DateAsc -> compareBy { it.modifiedMillis }
            FileSort.DateDesc -> compareByDescending { it.modifiedMillis }
        }
        return entries.sortedWith(compareByDescending<FileEntry> { it.isFolder }.then(comparator))
    }

    fun openFileFolder(id: String) {
        // Roots and folder entries both navigate; files themselves open the detail page.
        val folder = fileById(id)
        if (folder != null && folder.isFolder) {
            currentFileFolderId = folder.id
            fileSearch = ""
            selectedFileIds.clear()
            selectedFile = null
        } else if (fileRootById(id) != null) {
            currentFileFolderId = id
            fileSearch = ""
            selectedFileIds.clear()
            selectedFile = null
        }
    }

    /** Back one level: subfolder → its parent root; root → false (exit app). */
    fun backToFileRoot(): Boolean {
        val folder = fileById(currentFileFolderId) ?: return false
        currentFileFolderId = folder.folderId
        fileSearch = ""
        selectedFileIds.clear()
        return true
    }

    fun toggleFileSelection(id: String) {
        if (id in selectedFileIds) selectedFileIds.remove(id) else selectedFileIds.add(id)
    }

    fun clearFileSelection() { selectedFileIds.clear() }

    fun selectAllInCurrentFolder() {
        selectedFileIds.clear()
        selectedFileIds.addAll(filesInCurrentFolder().map { it.id })
    }

    fun canTrashSelection() = selectedFileIds.isNotEmpty() && currentFileFolderId != "trash"

    /** Moves the selection to trash (menu_move_to_trash). */
    fun trashSelectedFiles(): Boolean {
        if (selectedFileIds.isEmpty()) return false
        val ids = selectedFileIds.toSet()
        val updated = files.map { if (it.id in ids) it.copy(trashed = true) else it }
        files.clear(); files.addAll(updated)
        if (selectedFile in ids) selectedFile = null
        selectedFileIds.clear()
        filesMessage = "Moved to trash"
        return true
    }

    /** Restores every trashed entry (menu_restore_from_trash). */
    fun restoreTrashedFiles(): Boolean {
        if (files.none { it.trashed }) return false
        val updated = files.map { if (it.trashed) it.copy(trashed = false) else it }
        files.clear(); files.addAll(updated)
        filesMessage = "Restored"
        return true
    }

    /** Permanently deletes the selection (menu_permanently_delete). */
    fun deleteSelectedFilesForever(): Boolean {
        if (selectedFileIds.isEmpty()) return false
        val ids = selectedFileIds.toSet()
        files.removeAll { it.id in ids }
        if (selectedFile in ids) selectedFile = null
        selectedFileIds.clear()
        filesMessage = "Deleted"
        return true
    }

    /** Permanently deletes everything in trash (empty_trash_*). */
    fun emptyTrash() {
        files.removeAll { it.trashed }
        selectedFileIds.clear()
        filesMessage = "Trash emptied"
    }

    fun toggleFileStar(id: String) {
        val index = files.indexOfFirst { it.id == id }; if (index < 0) return
        files[index] = files[index].copy(starred = !files[index].starred)
    }

    /** Parent key for new entries: drilled folder, else the current concrete root (Recent/Trash fall back to Documents). */
    private fun creationFolder(): String = when {
        fileById(currentFileFolderId)?.isFolder == true -> currentFileFolderId
        fileRootById(currentFileFolderId) != null && currentFileFolderId !in listOf("recent", "trash") -> currentFileFolderId
        else -> "documents"
    }

    fun createFolder(rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) { filesMessage = "Enter a name"; return false }
        if (name.any { it == '/' || it == '\\' }) { filesMessage = "Invalid character: /"; return false }
        val id = "folder-${nextId++}"
        files.add(FileEntry(id, name, isFolder = true, folderId = creationFolder(), modifiedMillis = nowStamp()))
        filesMessage = "Created folder $name"
        return true
    }

    fun renameFile(id: String, rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) { filesMessage = "Enter a name"; return false }
        if (name.any { it == '/' || it == '\\' }) { filesMessage = "Invalid character: /"; return false }
        val index = files.indexOfFirst { it.id == id }; if (index < 0) return false
        files[index] = files[index].copy(name = name)
        filesMessage = "Renamed to $name"
        return true
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1_024L -> "$bytes B"
        bytes < 1_024L * 1_024L -> "${bytes / 1_024L} KB"
        bytes < 1_024L * 1_024L * 1_024L -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
        else -> String.format(java.util.Locale.US, "%.1f GB", bytes / 1_073_741_824.0)
    }

    fun formatFileDate(millis: Long): String =
        java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
            .format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.US))

    fun receiveCall(number: String, now: Long = System.nanoTime() / 1_000_000): Boolean {
        if (call != null || number.none { it.isDigit() }) return false
        ringingUntil = now + 30_000
        call = PreviewCall(number, incoming = true)
        return true
    }

    fun answerCall(): Boolean {
        val ringing = call?.takeIf { it.incoming && !it.connected } ?: return false
        call = ringing.copy(connected = true, connectedAtNanos = System.nanoTime())
        callElapsedMillis = 0L
        return true
    }

    fun endCall() {
        val active = call ?: return
        finishCall(if (!active.incoming) "Outgoing" else if (active.connected) "Incoming" else "Declined")
    }

    private fun finishCall(outcome: String) {
        val active = call ?: return
        val duration = active.connectedAtNanos?.let {
            ((System.nanoTime() - it) / 1_000_000_000L).toInt().coerceAtLeast(0)
        } ?: 0
        callHistory.add(0, CallEntry(active.number, callerName(active.number), outcome, System.currentTimeMillis(), duration))
        call = null
        callElapsedMillis = 0L
        lastDtmf = ""
        if (outcome == "Missed") notify(AppNotice("missed-call-${nextId++}", "phone", "Missed call", callerName(active.number)))
    }
    /**
     * Opens the alarm editor. [alarmId] null = new alarm (fields reset to the
     * next hour); otherwise fields are seeded from the existing alarm.
     */
    fun openAlarmEditor(alarmId: Int? = null) {
        editingAlarmId = alarmId
        alarmEditorError = null
        val existing = alarms.firstOrNull { it.id == alarmId }
        if (existing != null) {
            alarmHour = existing.hour.toString()
            alarmMinute = existing.minute.toString().padStart(2, '0')
            alarmLabelDraft = existing.label
            alarmDaysDraft.clear(); alarmDaysDraft.addAll(existing.days)
            alarmVibrateDraft = existing.vibrate
            alarmRingtoneDraft = existing.ringtone
            alarmSnoozeDraft = existing.snoozeMinutes
        } else {
            val nextHour = (clockNow.plusHours(1).hour)
            alarmHour = nextHour.toString()
            alarmMinute = "00"
            alarmLabelDraft = "Alarm"
            alarmDaysDraft.clear()
            alarmVibrateDraft = true
            alarmRingtoneDraft = "Pixel Sound (preview)"
            alarmSnoozeDraft = 10
        }
        showAlarmEditor = true
    }

    var alarmLabelDraft by mutableStateOf("Alarm")
    var alarmVibrateDraft by mutableStateOf(true)
    var alarmRingtoneDraft by mutableStateOf("Pixel Sound (preview)")
    var alarmSnoozeDraft by mutableStateOf(10)
    val alarmDaysDraft = mutableStateListOf<Int>()

    /**
     * Validates and saves the editor. Invalid input sets [alarmEditorError]
     * (DeskClock keeps the editor open); an identical time+days alarm is
     * merged/replaced instead of duplicated.
     */
    fun saveAlarmFromEditor(): Boolean {
        val hour = alarmHour.toIntOrNull()
        val minute = alarmMinute.toIntOrNull()
        if (hour == null || minute == null || hour !in 0..23 || minute !in 0..59 ||
            alarmHour.any { !it.isDigit() } || alarmMinute.any { !it.isDigit() }) {
            alarmEditorError = "Enter a valid time"
            return false
        }
        alarmEditorError = null
        val days = alarmDaysDraft.toSet()
        val label = alarmLabelDraft.trim().ifBlank { "Alarm" }
        val editingId = editingAlarmId
        val duplicate = alarms.firstOrNull {
            it.id != editingId && it.hour == hour && it.minute == minute && it.days == days
        }
        if (duplicate != null) alarms.remove(duplicate)
        val saved = Alarm(
            id = editingId ?: nextId++, hour = hour, minute = minute, enabled = true,
            label = label, days = days, vibrate = alarmVibrateDraft,
            ringtone = alarmRingtoneDraft, snoozeMinutes = alarmSnoozeDraft,
        )
        val index = alarms.indexOfFirst { it.id == saved.id }
        if (index >= 0) alarms[index] = saved else alarms.add(saved)
        showAlarmEditor = false
        return true
    }

    fun deleteAlarm(id: Int) {
        alarms.removeAll { it.id == id }
        snoozedUntil.remove(id)
        if (firingAlarmId == id) firingAlarmId = null
        notify(AppNotice("alarm-deleted-$id", "clock", "Alarm deleted", ""))
    }

    /** Next future occurrence (one-time alarms roll to tomorrow; repeating to next matching weekday). */
    fun nextOccurrence(alarm: Alarm, from: LocalDateTime): LocalDateTime {
        var candidate = from.toLocalDate().atTime(alarm.hour, alarm.minute)
        if (!candidate.isAfter(from)) candidate = candidate.plusDays(1)
        if (alarm.days.isEmpty()) return candidate
        repeat(7) {
            if (candidate.dayOfWeek.value in alarm.days) return candidate
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    fun snoozeFiring() {
        val alarm = firingAlarm() ?: return
        snoozedUntil[alarm.id] = System.currentTimeMillis() + alarm.snoozeMinutes * 60_000L
        firingAlarmId = null
        notify(AppNotice("alarm-${alarm.id}", "clock", alarm.label, "Snoozed"))
    }

    fun dismissFiring() {
        val alarm = firingAlarm() ?: return
        snoozedUntil.remove(alarm.id)
        snoozeNoticeShown.remove(alarm.id)
        if (alarm.days.isEmpty()) {
            val index = alarms.indexOfFirst { it.id == alarm.id }
            if (index >= 0) alarms[index] = alarm.copy(enabled = false)
        }
        firingAlarmId = null
    }

    fun addTimer(durationMillis: Long): TimerEntryState {
        val entry = TimerEntryState(nextTimerId++, durationMillis.coerceAtLeast(1000L))
        timers.add(entry)
        return entry
    }

    fun startTimerEntry(entry: TimerEntryState) {
        if (entry.finished) { entry.remainingMillis = entry.durationMillis; entry.finished = false }
        entry.endAtEpochMillis = System.currentTimeMillis() + entry.remainingMillis
        entry.running = true
    }

    fun pauseTimerEntry(entry: TimerEntryState) {
        entry.endAtEpochMillis?.let { entry.remainingMillis = (it - System.currentTimeMillis()).coerceAtLeast(0L) }
        entry.running = false
        entry.endAtEpochMillis = null
    }

    fun cancelTimerEntry(entry: TimerEntryState) {
        entry.running = false
        entry.finished = false
        entry.remainingMillis = entry.durationMillis
        entry.endAtEpochMillis = null
    }

    fun deleteTimerEntry(entry: TimerEntryState) { timers.remove(entry) }

    fun lap(): Boolean {
        if (!stopwatchRunning) return false
        laps.add(stopwatchMillis)
        return true
    }

    fun toggleStopwatch(now: Long = System.nanoTime() / 1_000_000) {
        if (stopwatchRunning) { tick(now); stopwatchBase = stopwatchMillis; stopwatchRunning = false }
        else { stopwatchStarted = now; stopwatchRunning = true }
    }
    fun resetStopwatch() { stopwatchRunning = false; stopwatchBase = 0; stopwatchMillis = 0; laps.clear() }
    fun tick(now: Long = System.nanoTime() / 1_000_000) {
        if (call?.let { it.incoming && !it.connected } == true && now >= ringingUntil) finishCall("Missed")
        val activeCall = call
        if (activeCall != null) {
            if (!activeCall.incoming && !activeCall.connected && activeCall.connectAtNanos > 0 && now >= activeCall.connectAtNanos) {
                call = activeCall.copy(connected = true, connectedAtNanos = now)
                callElapsedMillis = 0L
            } else if (activeCall.connected) {
                activeCall.connectedAtNanos?.let { callElapsedMillis = ((now - it) / 1_000_000L).coerceAtLeast(0L) }
            }
        }
        if (cameraCountdown > 0) {
            cameraCountdown = ((cameraDeadline - now).coerceAtLeast(0) + 999).div(1000).toInt()
            if (cameraCountdown == 0) takePhoto()
        }
        if (recording) recordingElapsedMillis = (System.currentTimeMillis() - recordingStartedAt).coerceAtLeast(0L)
        if (stopwatchRunning) stopwatchMillis = stopwatchBase + (now - stopwatchStarted).coerceAtLeast(0)
        val nowMillis = System.currentTimeMillis()
        for (entry in timers) {
            if (!entry.running) continue
            val end = entry.endAtEpochMillis ?: continue
            entry.remainingMillis = (end - nowMillis).coerceAtLeast(0L)
            if (entry.remainingMillis == 0L) {
                entry.running = false
                entry.finished = true
                entry.endAtEpochMillis = null
                notify(AppNotice("timer-${entry.id}", "clock", "Timer finished", "Your timer is done"))
            }
        }
        if (firingAlarmId == null) {
            val due = snoozedUntil.entries.firstOrNull { it.value <= nowMillis }
            if (due != null) {
                snoozedUntil.remove(due.key)
                firingAlarmId = due.key
                snoozeNoticeShown.remove(due.key)
            }
        }
    }
    fun checkAlarms(time: LocalDateTime) {
        firedAlarms.removeAll { it.second != time.toLocalDate() }
        alarms.filter { alarm ->
            alarm.enabled && alarm.hour == time.hour && alarm.minute == time.minute &&
                (alarm.days.isEmpty() || time.dayOfWeek.value in alarm.days)
        }.forEach { alarm ->
            if (firedAlarms.add(alarm.id to time.toLocalDate())) {
                firingAlarmId = alarm.id
                notify(AppNotice("alarm-${alarm.id}", "clock", alarm.label, "%02d:%02d".format(alarm.hour, alarm.minute)))
            }
        }
        val bedtime = bedtimeSchedule?.first ?: return
        if (bedtimeEnabled && time.hour == bedtime.hour && time.minute == bedtime.minute &&
            lastBedtimeNotice != time.toLocalDate()) {
            lastBedtimeNotice = time.toLocalDate()
            notify(AppNotice("bedtime", "clock", "Time to wind down", "Your wake time is ${bedtimeSchedule?.second}"))
        }
    }

    fun restoreBedtime(start: java.time.LocalTime, end: java.time.LocalTime, enabled: Boolean) {
        bedtimeSchedule = start to end
        bedtimeEnabled = enabled
        bedtimeDraft = start.toString()
        wakeDraft = end.toString()
        bedtimeError = false
    }

    fun saveBedtime(): Boolean {
        val bedtime = runCatching { java.time.LocalTime.parse(bedtimeDraft.trim()) }.getOrNull()
        val wake = runCatching { java.time.LocalTime.parse(wakeDraft.trim()) }.getOrNull()
        bedtimeError = bedtime == null || wake == null || bedtime == wake
        if (bedtimeError) return false
        bedtimeSchedule = requireNotNull(bedtime) to requireNotNull(wake)
        bedtimeEnabled = true
        // DeskClock bedtime schedules a wake alarm; keep one dedicated alarm in sync.
        val existing = alarms.firstOrNull { it.label == "Bedtime wake-up" }
        if (existing != null) {
            val index = alarms.indexOf(existing)
            alarms[index] = existing.copy(hour = wake.hour, minute = wake.minute, enabled = true)
        } else {
            alarms.add(Alarm(nextId++, wake.hour, wake.minute, true, "Bedtime wake-up"))
        }
        return true
    }
    fun takePhoto() {
        if (cameraIsVideoMode()) {
            if (recording) {
                recording = false
                recordingElapsedMillis = 0L
                val id = nextId++
                photos.add(0, PreviewPhoto(id, "VID_%04d.mp4".format(id), photos.size % 3,
                    cameraZoom, cameraFront, cameraAspectRatio,
                    createdMillis = nowStamp(), location = "Ho Chi Minh City"))
                notify(AppNotice("camera", "camera", "Video saved", "Added to local preview gallery"))
            } else {
                recording = true
                recordingStartedAt = System.currentTimeMillis()
                recordingElapsedMillis = 0L
            }
        }
        else {
            val id = nextId++
            photos.add(0, PreviewPhoto(id, "IMG_%04d.jpg".format(id), photos.size % 3,
                cameraZoom, cameraFront, cameraAspectRatio,
                createdMillis = nowStamp(), location = "Ho Chi Minh City"))
            notify(AppNotice("camera", "camera", "Photo saved", "Added to local preview gallery"))
        }
    }

    // ---- Photos (Gallery2-structured library) ----

    /** Photos visible in the current mode + search, newest first. */
    fun visiblePhotos(): List<PreviewPhoto> {
        val query = photoSearch.trim()
        return photos.filter { photo ->
            when (photoMode) {
                "Favorites" -> photo.favorite && !photo.trashed
                "Trash" -> photo.trashed
                else -> !photo.trashed
            }
        }.filter { photo ->
            query.isEmpty() || photo.title.contains(query, ignoreCase = true)
        }.sortedByDescending { it.createdMillis }
    }

    fun trashedPhotos(): List<PreviewPhoto> = photos.filter { it.trashed }

    /** Month sections ("MMMM yyyy") for the grid, newest first. */
    fun photoSections(): List<Pair<String, List<PreviewPhoto>>> {
        val zone = java.time.ZoneId.of("Asia/Ho_Chi_Minh")
        val formatter = java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.US)
        return visiblePhotos().groupBy { photo ->
            if (photo.createdMillis > 0L) {
                java.time.Instant.ofEpochMilli(photo.createdMillis).atZone(zone).format(formatter)
            } else {
                "Unknown date"
            }
        }.entries.map { it.key to it.value }
    }

    fun photoById(id: Int?) = photos.firstOrNull { it.id == id }

    fun togglePhotoFavorite(id: Int) {
        val index = photos.indexOfFirst { it.id == id }; if (index < 0) return
        val updated = photos[index].copy(favorite = !photos[index].favorite)
        photos[index] = updated
        photoMessage = if (updated.favorite) "Added to favorites" else "Removed from favorites"
    }

    /** Moves to trash (recoverable via Undo / Trash mode), never destroys immediately. */
    fun trashPhoto(id: Int) {
        val index = photos.indexOfFirst { it.id == id }; if (index < 0) return
        lastTrashedPhoto = photos[index] to index
        photos[index] = photos[index].copy(trashed = true)
        selectedPhotoIds.remove(id)
        if (selectedPhoto == id) selectedPhoto = null
        photoMessage = "Moved to trash"
    }

    fun undoTrashPhoto(): Boolean {
        val (photo, index) = lastTrashedPhoto ?: return false
        val current = photos.indexOfFirst { it.id == photo.id }
        if (current >= 0) photos[current] = photos[current].copy(trashed = false)
        else photos.add(index.coerceIn(0, photos.size), photo.copy(trashed = false))
        lastTrashedPhoto = null
        photoMessage = null
        return true
    }

    fun canUndoPhotoTrash() = lastTrashedPhoto != null

    fun restorePhoto(id: Int) {
        val index = photos.indexOfFirst { it.id == id }; if (index < 0) return
        photos[index] = photos[index].copy(trashed = false)
        selectedPhotoIds.remove(id)
        photoMessage = "Restored"
    }

    fun deletePhotoForever(id: Int) {
        photos.removeAll { it.id == id }
        selectedPhotoIds.remove(id)
        if (selectedPhoto == id) selectedPhoto = null
        photoMessage = "Deleted forever"
    }

    fun emptyPhotoTrash() {
        photos.removeAll { it.trashed }
        selectedPhotoIds.clear()
        photoMessage = "Trash emptied"
    }

    fun togglePhotoSelection(id: Int) {
        if (id in selectedPhotoIds) selectedPhotoIds.remove(id) else selectedPhotoIds.add(id)
    }

    /** Previous photo in the visible (newest-first) ordering, or null at the start. */
    fun previousPhotoId(): Int? {
        val visible = visiblePhotos()
        val index = visible.indexOfFirst { it.id == selectedPhoto }
        return if (index > 0) visible[index - 1].id else null
    }

    fun nextPhotoId(): Int? {
        val visible = visiblePhotos()
        val index = visible.indexOfFirst { it.id == selectedPhoto }
        return if (index >= 0 && index < visible.lastIndex) visible[index + 1].id else null
    }

    fun formatPhotoDate(millis: Long): String {
        if (millis <= 0L) return ""
        return java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
            .format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", java.util.Locale.US))
    }

    fun pressShutter(now: Long = System.nanoTime() / 1_000_000) {
        if (cameraCountdown > 0) {
            cameraCountdown = 0
        } else if (cameraTimerSeconds > 0 && !cameraIsVideoMode()) {
            cameraCountdown = cameraTimerSeconds
            cameraDeadline = now + cameraTimerSeconds * 1000L
        } else takePhoto()
    }

    fun selectCameraMode(mode: String) {
        cameraCountdown = 0
        cameraMode = mode
        recording = false
        recordingElapsedMillis = 0L
    }
    fun back(appId: String): Boolean = when {
        appId == "messages" && showConversationDetails -> { showConversationDetails = false; true }
        appId == "messages" && conversationId != null -> {
            if (messageDraft.isNotBlank()) messageDrafts[conversationId!!] = messageDraft else messageDrafts.remove(conversationId!!)
            conversationId = null; messageDraft = ""; messageAttachment = null; showEmojiPicker = false; true
        }
        appId == "messages" && composing -> { composing = false; newRecipient = ""; selectedComposeIds.clear(); true }
        appId == "messages" && messageSearch.isNotEmpty() -> { messageSearch = ""; true }
        appId == "messages" && showingArchived -> { showingArchived = false; true }
        appId == "phone" && call != null -> { endCall(); true }
        // Keypad is a full-screen surface without the tab bar (reference):
        // Back returns to the Recents tab.
        appId == "phone" && phoneTab == "Keypad" -> { phoneTab = "Recents"; true }
        appId == "camera" && showCameraSettings -> { showCameraSettings = false; true }
        appId == "photos" && selectedPhotoIds.isNotEmpty() -> { selectedPhotoIds.clear(); true }
        appId == "photos" && selectedPhoto != null -> { selectedPhoto = null; true }
        appId == "photos" && photoSearch.isNotEmpty() -> { photoSearch = ""; true }
        appId == "files" && selectedFileIds.isNotEmpty() -> { selectedFileIds.clear(); true }
        appId == "files" && selectedFile != null -> { selectedFile = null; true }
        appId == "files" && fileSearch.isNotEmpty() -> { fileSearch = ""; true }
        appId == "files" -> backToFileRoot()
        appId == "contacts" && showContactEditor -> {
            if (contactEditorDirty()) showContactDiscard = true else closeContactEditor()
            true
        }
        appId == "contacts" && contactTab == "Organize" -> { contactTab = "Contacts"; true }
        appId == "contacts" && selectedContact != null -> { selectedContact = null; contactMessage = null; true }
        else -> false
    }
}

class CalculatorState {
    var expression by mutableStateOf("")
    var result by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    /** Live preview of the current expression (DeskClock two-line display result). */
    var preview by mutableStateOf<String?>(null)
    var degrees by mutableStateOf(false)
    var inverse by mutableStateOf(false)
    var showHistory by mutableStateOf(false)
    val history = mutableStateListOf<Pair<String, String>>()
    private var evaluated = false

    fun toggleDegrees() {
        degrees = !degrees
        refreshPreview()
    }

    fun toggleInverse() { inverse = !inverse }

    fun refreshPreview() {
        preview = if (expression.isEmpty() || evaluated) null else runCatching {
            Calculator.formatResult(Calculator.evaluate(expression, degrees))
        }.getOrNull()
    }

    fun press(key: String) {
        when (key) {
            "AC" -> { expression = ""; result = ""; preview = null; error = null; evaluated = false }
            "⌫" -> { expression = expression.dropLast(1); result = ""; error = null; evaluated = false; refreshPreview() }
            "=" -> {
                try {
                    val value = Calculator.evaluate(expression, degrees)
                    result = Calculator.formatResult(value)
                    history.add(0, expression to result)
                    if (history.size > 50) history.removeAt(history.lastIndex)
                    error = null; evaluated = true; preview = null
                } catch (failure: IllegalArgumentException) { error = failure.message ?: "Bad expression" }
            }
            else -> {
                if (evaluated) { expression = if (key in listOf("+", "−", "×", "÷", "^", "%", "!")) result else ""; result = ""; evaluated = false }
                expression += key; error = null; refreshPreview()
            }
        }
    }

    fun restoreHistory(entries: List<Pair<String, String>>) {
        history.clear()
        history.addAll(entries.take(50))
    }
}

/**
 * Deterministic parser ported from ExactCalculator semantics (main-tip fallback
 * `7265aa3a…`, no QPR2 branch exists): precedence, right-associative power,
 * implicit multiplication, percent-of-base for additive chains, DEG/RAD trig
 * with inverse functions, and ExactCalculator error strings
 * (`error_zero_divide` "Can't divide by 0", `error_syntax` "Bad expression",
 * `error_overflow` "Infinite?", `error_nan` "Not a number").
 * Factorials use doubles like the upstream evaluator's double path.
 */
object Calculator {
    fun evaluate(input: String, degrees: Boolean = false): Double {
        val source = input.replace('×', '*').replace('÷', '/').replace('−', '-').filterNot { it.isWhitespace() }
        require(source.length in 1..512) { "Bad expression" }
        var position = 0
        var depth = 0
        fun take(char: Char): Boolean = if (source.getOrNull(position) == char) { position++; true } else false
        fun syntaxError(): Nothing = throw IllegalArgumentException("Bad expression")
        lateinit var expression: () -> Double
        lateinit var unary: () -> Pair<Double, Boolean>

        fun applyFunction(name: String, arg: Double): Double {
            fun toRad(v: Double) = if (degrees) Math.toRadians(v) else v
            fun fromRad(v: Double) = if (degrees) Math.toDegrees(v) else v
            return when (name) {
                "sin" -> sin(toRad(arg))
                "cos" -> cos(toRad(arg))
                "tan" -> {
                    if (degrees) {
                        val reduced = ((arg % 180.0) + 180.0) % 180.0
                        if (reduced == 90.0) throw IllegalArgumentException("Not a number")
                    }
                    tan(toRad(arg))
                }
                "asin" -> fromRad(asin(arg))
                "acos" -> fromRad(acos(arg))
                "atan" -> fromRad(atan(arg))
                "ln" -> ln(arg)
                "log" -> log10(arg)
                "exp" -> exp(arg)
                "sqrt" -> sqrt(arg)
                "abs" -> abs(arg)
                else -> syntaxError()
            }
        }

        fun primary(): Double {
            require(++depth <= 64) { "Bad expression" }
            val value = when {
                take('(') -> expression().also { if (!take(')')) syntaxError() }
                source.getOrNull(position)?.isDigit() == true || source.getOrNull(position) == '.' -> {
                    val start = position
                    while (source.getOrNull(position)?.let { it.isDigit() || it == '.' } == true) position++
                    if (source.getOrNull(position) == 'E' || source.getOrNull(position) == 'e' && source.getOrNull(position + 1)?.let { it.isDigit() || it == '-' || it == '+' } == true) {
                        position++; if (source.getOrNull(position) in listOf('+', '-')) position++
                        while (source.getOrNull(position)?.isDigit() == true) position++
                    }
                    source.substring(start, position).toDoubleOrNull() ?: syntaxError()
                }
                take('π') -> PI
                else -> {
                    val start = position
                    while (source.getOrNull(position)?.isLetter() == true) position++
                    val name = source.substring(start, position)
                    if (name == "e") E else {
                        if (name !in setOf("sin", "cos", "tan", "asin", "acos", "atan", "ln", "log", "exp", "sqrt", "abs")) syntaxError()
                        if (!take('(')) syntaxError()
                        val arg = expression()
                        if (!take(')')) syntaxError()
                        applyFunction(name, arg)
                    }
                }
            }
            depth--; return value
        }

        fun postfix(): Pair<Double, Boolean> {
            var value = primary()
            var wasPercent = false
            while (true) {
                when {
                    take('%') -> { value /= 100; wasPercent = true }
                    take('!') -> {
                        if (!(value >= 0 && value <= 170 && value == floor(value))) throw IllegalArgumentException("Not a number")
                        value = (1..value.toInt()).fold(1.0) { acc, n -> acc * n }
                        wasPercent = false
                    }
                    else -> return value to wasPercent
                }
            }
        }

        fun power(): Pair<Double, Boolean> {
            val (base, wasPercent) = postfix()
            return if (take('^')) {
                val (exponent, _) = unary()
                base.pow(exponent) to false
            } else base to wasPercent
        }

        unary = {
            when {
                take('+') -> unary()
                take('-') -> { val (v, p) = unary(); (-v) to p }
                else -> power()
            }
        }

        fun startsFactor(): Boolean {
            val c = source.getOrNull(position) ?: return false
            return c == '(' || c == '.' || c.isDigit() || c == 'π' || c.isLetter()
        }

        fun product(): Pair<Double, Boolean> {
            var (value, wasPercent) = unary()
            while (true) {
                when {
                    take('*') -> { val (r, _) = unary(); value *= r; wasPercent = false }
                    take('/') -> {
                        val (divisor, _) = unary()
                        if (divisor == 0.0) throw IllegalArgumentException("Can't divide by 0")
                        value /= divisor; wasPercent = false
                    }
                    startsFactor() -> { val (r, _) = unary(); value *= r; wasPercent = false }
                    else -> return value to wasPercent
                }
            }
        }

        expression = {
            var (left, _) = product()
            while (position < source.length && source[position] in "+-") {
                val op = source[position++]
                val (right, rightWasPercent) = product()
                val term = if (rightWasPercent) left * right else right
                left = if (op == '+') left + term else left - term
            }
            left
        }
        val value = expression()
        if (position != source.length) syntaxError()
        if (value.isNaN()) throw IllegalArgumentException("Not a number")
        if (!value.isFinite()) throw IllegalArgumentException("Infinite?")
        return value
    }

    /**
     * Result formatting: integers print plainly; other values use 12 significant
     * digits with trailing zeros trimmed (ExactCalculator's full digit-scroll
     * formatter is not ported; see FIDELITY).
     */
    fun formatResult(value: Double): String {
        if (value == 0.0) return "0"
        if (value == floor(value) && abs(value) <= 1e15) return value.toLong().toString()
        val formatted = String.format(java.util.Locale.US, "%.12g", value)
        val trimmed = if (formatted.contains('.') && !formatted.contains('E') && !formatted.contains('e')) {
            formatted.trimEnd('0').trimEnd('.')
        } else formatted
        return trimmed.replace('E', 'E')
    }
}
