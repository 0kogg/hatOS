package com.hui.apps

import androidx.compose.runtime.*
import kotlin.math.*
import java.time.LocalDateTime
import java.time.LocalDate

data class AppNotice(val id: String, val appId: String, val title: String, val text: String)
data class Contact(val id: String, val name: String, val number: String, val favorite: Boolean = false)
data class Message(val text: String, val fromMe: Boolean, val time: String = "9:41",
    val attachment: PreviewPhoto? = null, val reaction: String? = null)
data class Conversation(val id: String, val name: String, val number: String, val messages: List<Message>)
data class CallEntry(val number: String, val label: String, val outcome: String = "Outgoing")
data class PreviewCall(val number: String, val connected: Boolean = false, val muted: Boolean = false,
    val speaker: Boolean = false, val incoming: Boolean = false)
data class Alarm(val id: Int, val hour: Int, val minute: Int, val enabled: Boolean = true, val label: String = "Alarm")
data class PreviewPhoto(val id: Int, val title: String, val palette: Int,
    val zoom: Float = 1f, val mirrored: Boolean = false, val aspectRatio: Float = 3f / 4f)

class AppsState(private val notify: (AppNotice) -> Unit = {}) {
    val contacts = mutableStateListOf(Contact("alex", "Alex Morgan", "+1 555 0101", true), Contact("sam", "Sam Rivera", "+1 555 0102", true), Contact("taylor", "Taylor Chen", "+1 555 0103"))
    val conversations = mutableStateListOf(
        Conversation("alex", "Alex Morgan", "+1 555 0101", listOf(Message("Hey! How's your day going?", false), Message("Good! See you this evening.", true), Message("Are we still meeting at 6?", false))),
        Conversation("sam", "Sam Rivera", "+1 555 0102", listOf(Message("I sent over the photos.", false))),
    )
    var conversationId by mutableStateOf<String?>(null)
    var messageDraft by mutableStateOf("")
    var messageAttachment by mutableStateOf<PreviewPhoto?>(null)
    var messageSearch by mutableStateOf("")
    var newRecipient by mutableStateOf("")
    var composing by mutableStateOf(false)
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
    var timerInput by mutableStateOf("5")
    var timerRunning by mutableStateOf(false)
        private set
    var timerRemaining by mutableStateOf(0L)
        private set
    private var timerEnd = 0L
    var cameraMode by mutableStateOf("Photo")
    var cameraZoom by mutableStateOf(1f)
    var cameraFlash by mutableStateOf(false)
    var cameraFront by mutableStateOf(false)
    var cameraRatio by mutableStateOf("4:3")
    var cameraGrid by mutableStateOf(false)
    var cameraTimerSeconds by mutableStateOf(0)
    var cameraCountdown by mutableStateOf(0)
        private set
    private var cameraDeadline = 0L
    val cameraAspectRatio get() = when (cameraRatio) { "16:9" -> 9f / 16f; "1:1" -> 1f; else -> 3f / 4f }
    var recording by mutableStateOf(false)
    val photos = mutableStateListOf(PreviewPhoto(1, "Morning light", 0), PreviewPhoto(2, "Quiet coast", 1), PreviewPhoto(3, "Blue hour", 2))
    var selectedPhoto by mutableStateOf<Int?>(null)
    var selectedFile by mutableStateOf<String?>(null)
    var contactQuery by mutableStateOf("")
    var selectedContact by mutableStateOf<String?>(null)
    val calculator = CalculatorState()
    private var nextId = 10

    val matchingConversations: List<Conversation> get() {
        val query = messageSearch.trim()
        return conversations.filter { thread ->
            thread.name.contains(query, ignoreCase = true) || thread.number.contains(query) ||
                thread.messages.any { it.text.contains(query, ignoreCase = true) || it.attachment?.title?.contains(query, ignoreCase = true) == true }
        }
    }

    fun openConversation(id: String) {
        require(conversations.any { it.id == id })
        conversationId = id
        composing = false
        messageDraft = ""
        messageAttachment = null
    }
    fun composeTo(number: String): Boolean {
        val cleaned = number.trim(); if (cleaned.isEmpty()) return false
        val existing = conversations.firstOrNull { it.number == cleaned || it.name.equals(cleaned, true) }
        val id = existing?.id ?: "thread-${nextId++}"
        if (existing == null) conversations.add(0, Conversation(id, contacts.firstOrNull { it.number == cleaned }?.name ?: cleaned, cleaned, emptyList()))
        openConversation(id); newRecipient = ""; return true
    }
    fun sendMessage(): Boolean {
        val id = conversationId ?: return false
        val text = messageDraft.trim(); if (text.isEmpty() && messageAttachment == null) return false
        val index = conversations.indexOfFirst { it.id == id }; if (index < 0) return false
        conversations[index] = conversations[index].copy(messages = conversations[index].messages +
            Message(text, true, attachment = messageAttachment))
        messageDraft = ""
        messageAttachment = null
        return true
    }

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
        conversations[index] = thread.copy(messages = thread.messages + Message(text, false))
        notify(AppNotice("message-$id", "messages", thread.name, text))
    }
    fun replyToNotification(id: String, text: String): Boolean {
        val thread = id.removePrefix("message-").let { if (it == "1") "alex" else it }
        if (conversations.none { it.id == thread } || text.isBlank()) return false
        val index = conversations.indexOfFirst { it.id == thread }
        conversations[index] = conversations[index].copy(messages = conversations[index].messages + Message(text.trim(), true))
        return true
    }
    fun placeCall(number: String = dialedNumber): Boolean {
        if (call != null || number.none { it.isDigit() }) return false
        call = PreviewCall(number); return true
    }
    fun callerName(number: String) = contacts.firstOrNull { it.number == number }?.name ?: number

    fun receiveCall(number: String, now: Long = System.nanoTime() / 1_000_000): Boolean {
        if (call != null || number.none { it.isDigit() }) return false
        ringingUntil = now + 30_000
        call = PreviewCall(number, incoming = true)
        return true
    }

    fun answerCall(): Boolean {
        val ringing = call?.takeIf { it.incoming && !it.connected } ?: return false
        call = ringing.copy(connected = true)
        return true
    }

    fun endCall() {
        val active = call ?: return
        finishCall(if (!active.incoming) "Outgoing" else if (active.connected) "Incoming" else "Declined")
    }

    private fun finishCall(outcome: String) {
        val active = call ?: return
        callHistory.add(0, CallEntry(active.number, callerName(active.number), outcome))
        call = null
        if (outcome == "Missed") notify(AppNotice("missed-call-${nextId++}", "phone", "Missed call", callerName(active.number)))
    }
    fun addAlarm(): Boolean {
        val hour = alarmHour.toIntOrNull() ?: return false
        val minute = alarmMinute.toIntOrNull() ?: return false
        if (hour !in 0..23 || minute !in 0..59) return false
        alarms.add(Alarm(nextId++, hour, minute)); return true
    }
    fun toggleStopwatch(now: Long = System.nanoTime() / 1_000_000) {
        if (stopwatchRunning) { tick(now); stopwatchBase = stopwatchMillis; stopwatchRunning = false }
        else { stopwatchStarted = now; stopwatchRunning = true }
    }
    fun resetStopwatch() { stopwatchRunning = false; stopwatchBase = 0; stopwatchMillis = 0; laps.clear() }
    fun startTimer(now: Long = System.nanoTime() / 1_000_000): Boolean {
        val seconds = timerInput.toLongOrNull()?.takeIf { it in 1..86400 } ?: return false
        timerRemaining = seconds * 1000; timerEnd = now + timerRemaining; timerRunning = true; return true
    }
    fun cancelTimer() { timerRunning = false; timerRemaining = 0 }
    fun tick(now: Long = System.nanoTime() / 1_000_000) {
        if (call?.let { it.incoming && !it.connected } == true && now >= ringingUntil) finishCall("Missed")
        if (cameraCountdown > 0) {
            cameraCountdown = ((cameraDeadline - now).coerceAtLeast(0) + 999).div(1000).toInt()
            if (cameraCountdown == 0) takePhoto()
        }
        if (stopwatchRunning) stopwatchMillis = stopwatchBase + (now - stopwatchStarted).coerceAtLeast(0)
        if (timerRunning) {
            timerRemaining = (timerEnd - now).coerceAtLeast(0)
            if (timerRemaining == 0L) { timerRunning = false; notify(AppNotice("timer", "clock", "Timer finished", "Your timer is done")) }
        }
    }
    fun checkAlarms(time: LocalDateTime) {
        firedAlarms.removeAll { it.second != time.toLocalDate() }
        alarms.filter { it.enabled && it.hour == time.hour && it.minute == time.minute }.forEach { alarm ->
            if (firedAlarms.add(alarm.id to time.toLocalDate())) notify(AppNotice("alarm-${alarm.id}", "clock", alarm.label, "%02d:%02d".format(alarm.hour, alarm.minute)))
        }
        val bedtime = bedtimeSchedule?.first ?: return
        if (bedtimeEnabled && time.hour == bedtime.hour && time.minute == bedtime.minute &&
            lastBedtimeNotice != time.toLocalDate()) {
            lastBedtimeNotice = time.toLocalDate()
            notify(AppNotice("bedtime", "clock", "Time to wind down", "Your wake time is ${bedtimeSchedule?.second}"))
        }
    }

    fun saveBedtime(): Boolean {
        val bedtime = runCatching { java.time.LocalTime.parse(bedtimeDraft.trim()) }.getOrNull()
        val wake = runCatching { java.time.LocalTime.parse(wakeDraft.trim()) }.getOrNull()
        bedtimeError = bedtime == null || wake == null || bedtime == wake
        if (bedtimeError) return false
        bedtimeSchedule = requireNotNull(bedtime) to requireNotNull(wake)
        bedtimeEnabled = true
        return true
    }
    fun takePhoto() {
        if (cameraMode == "Video") recording = !recording
        else {
            photos.add(0, PreviewPhoto(nextId++, "Preview photo ${photos.size + 1}", photos.size % 3,
                cameraZoom, cameraFront, cameraAspectRatio))
            notify(AppNotice("camera", "camera", "Photo saved", "Added to local preview gallery"))
        }
    }

    fun pressShutter(now: Long = System.nanoTime() / 1_000_000) {
        if (cameraCountdown > 0) {
            cameraCountdown = 0
        } else if (cameraTimerSeconds > 0 && cameraMode != "Video") {
            cameraCountdown = cameraTimerSeconds
            cameraDeadline = now + cameraTimerSeconds * 1000L
        } else takePhoto()
    }

    fun selectCameraMode(mode: String) {
        cameraCountdown = 0
        cameraMode = mode
        recording = false
    }
    fun back(appId: String): Boolean = when {
        appId == "messages" && conversationId != null -> { conversationId = null; messageDraft = ""; messageAttachment = null; true }
        appId == "messages" && composing -> { composing = false; true }
        appId == "messages" && messageSearch.isNotEmpty() -> { messageSearch = ""; true }
        appId == "phone" && call != null -> { endCall(); true }
        appId == "photos" && selectedPhoto != null -> { selectedPhoto = null; true }
        appId == "files" && selectedFile != null -> { selectedFile = null; true }
        appId == "contacts" && selectedContact != null -> { selectedContact = null; true }
        else -> false
    }
}

class CalculatorState {
    var expression by mutableStateOf("")
    var result by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var scientific by mutableStateOf(false)
    var showHistory by mutableStateOf(false)
    val history = mutableStateListOf<Pair<String, String>>()
    private var evaluated = false
    fun press(key: String) {
        when (key) {
            "AC" -> { expression = ""; result = ""; error = null; evaluated = false }
            "⌫" -> { expression = expression.dropLast(1); error = null; evaluated = false }
            "=" -> {
                try {
                    val value = Calculator.evaluate(expression)
                    result = if (abs(value) < 1e15 && value == floor(value)) value.toLong().toString() else "%.10g".format(java.util.Locale.US, value)
                    history.add(0, expression to result); error = null; evaluated = true
                } catch (failure: IllegalArgumentException) { error = failure.message ?: "Invalid expression" }
            }
            else -> {
                if (evaluated) { expression = if (key in listOf("+", "−", "×", "÷", "^", "%", "!")) result else ""; evaluated = false }
                expression += key; error = null
            }
        }
    }
}

/** Small deterministic parser; no scripting engine or arbitrary code execution. Angles are radians. */
object Calculator {
    fun evaluate(input: String): Double {
        val source = input.replace('×', '*').replace('÷', '/').replace('−', '-').filterNot { it.isWhitespace() }
        require(source.length in 1..512) { "Enter an expression (up to 512 characters)" }
        var position = 0
        var depth = 0
        fun take(char: Char): Boolean = if (source.getOrNull(position) == char) { position++; true } else false
        lateinit var expression: () -> Double
        lateinit var unary: () -> Double
        fun primary(): Double {
            require(++depth <= 64) { "Expression too deeply nested" }
            val value = when {
                take('(') -> expression().also { require(take(')')) { "Missing closing parenthesis" } }
                source.getOrNull(position)?.isDigit() == true || source.getOrNull(position) == '.' -> {
                    val start = position
                    while (source.getOrNull(position)?.let { it.isDigit() || it == '.' } == true) position++
                    if (source.getOrNull(position) == 'E' || source.getOrNull(position) == 'e' && source.getOrNull(position + 1)?.let { it.isDigit() || it == '-' || it == '+' } == true) {
                        position++; if (source.getOrNull(position) in listOf('+', '-')) position++
                        while (source.getOrNull(position)?.isDigit() == true) position++
                    }
                    source.substring(start, position).toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number")
                }
                take('π') -> PI
                else -> {
                    val start = position
                    while (source.getOrNull(position)?.isLetter() == true) position++
                    val name = source.substring(start, position)
                    if (name == "e") E else {
                        require(name in setOf("sin", "cos", "tan", "ln", "log", "sqrt", "abs")) { "Expected a number or function" }
                        require(take('(')) { "Function needs parentheses" }
                        val arg = expression(); require(take(')')) { "Missing closing parenthesis" }
                        when (name) { "sin" -> sin(arg); "cos" -> cos(arg); "tan" -> tan(arg); "ln" -> ln(arg); "log" -> log10(arg); "sqrt" -> sqrt(arg); else -> abs(arg) }
                    }
                }
            }
            depth--; return value
        }
        fun postfix(): Double {
            var value = primary()
            while (true) {
                when {
                    take('%') -> value /= 100
                    take('!') -> { require(value >= 0 && value <= 170 && value == floor(value)) { "Factorial requires an integer from 0 to 170" }; value = (1..value.toInt()).fold(1.0) { acc, n -> acc * n } }
                    else -> return value
                }
            }
        }
        fun power(): Double { val value = postfix(); return if (take('^')) value.pow(unary()) else value }
        unary = { when { take('+') -> unary(); take('-') -> -unary(); else -> power() } }
        fun product(): Double {
            var value = unary()
            while (true) when { take('*') -> value *= unary(); take('/') -> { val divisor = unary(); require(divisor != 0.0) { "Cannot divide by zero" }; value /= divisor }; else -> return value }
        }
        expression = {
            var value = product()
            while (position < source.length && source[position] in "+-") { val op = source[position++]; val right = product(); value = if (op == '+') value + right else value - right }
            value
        }
        val value = expression()
        require(position == source.length) { "Unexpected input at ${position + 1}" }
        require(value.isFinite()) { "Result is outside the real number range" }
        return value
    }
}
