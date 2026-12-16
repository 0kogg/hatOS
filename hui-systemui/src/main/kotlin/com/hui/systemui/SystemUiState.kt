package com.hui.systemui

import com.hui.tokens.keyguard.BouncerContentTokens
import com.hui.tokens.keyguard.SceneSwipeCommit
import androidx.compose.runtime.*
import com.hui.tokens.dimen.ShadeConfig
import kotlin.math.abs

enum class ShadePanel { NOTIFICATIONS, QUICK_SETTINGS }
enum class SecurityMode { SWIPE, PIN, PATTERN, PASSWORD }
enum class NotificationKind { MESSAGE, BIG_TEXT, INBOX, MEDIA, CALL, PROGRESS, LIVE_UPDATE }
data class PhoneNotification(
    val id: String, val appId: String, val appName: String, val symbol: String,
    val title: String, val body: String, val kind: NotificationKind = NotificationKind.BIG_TEXT,
    val ongoing: Boolean = false, val silent: Boolean = false, val progress: Float? = null,
)
data class QuickTile(val id: String, val title: String, val symbol: String, val wide: Boolean = true)

object QuickTiles {
    val all = listOf(
        QuickTile("internet", "Internet", "wifi"), QuickTile("bluetooth", "Bluetooth", "bluetooth"),
        QuickTile("flashlight", "Flashlight", "flashlight_on"), QuickTile("dnd", "Do Not Disturb", "do_not_disturb_on"),
        QuickTile("airplane", "Airplane mode", "airplanemode_active"), QuickTile("battery", "Battery Saver", "battery_saver"),
        QuickTile("dark", "Dark theme", "dark_mode"), QuickTile("rotate", "Auto-rotate", "screen_rotation"),
        QuickTile("hotspot", "Hotspot", "wifi_tethering"), QuickTile("location", "Location", "location_on"),
        QuickTile("record", "Screen record", "screen_record"), QuickTile("volume", "Sound", "volume_up"),
        QuickTile("alarm", "Alarm", "alarm"), QuickTile("device", "Device controls", "home"),
        QuickTile("wallet", "Wallet", "wallet"),
    )
    fun get(id: String) = all.first { it.id == id }
}

/** Desktop simulation state; these controls never change the host computer's radios or power. */
class SystemUiState(
    themeState: MutableState<Boolean> = mutableStateOf(false),
    initiallyLocked: Boolean = true,
) {
    var darkTheme by themeState
    var locked by mutableStateOf(initiallyLocked)
        private set
    var awake by mutableStateOf(true)
        private set
    var bouncer by mutableStateOf(false)
        private set
    var securityMode by mutableStateOf(SecurityMode.SWIPE)
    /** Live swipe-to-bouncer progress (0..1) while the finger is down on the lockscreen; null otherwise. */
    var bouncerDragProgress by mutableStateOf<Float?>(null)
    var credentialInput by mutableStateOf("")
    var credentialError by mutableStateOf<String?>(null)
        private set
    /** Secondary status line (BouncerMessagePair.second), e.g. the lockout shortlink text. */
    var credentialErrorSecondary by mutableStateOf<String?>(null)
        private set
    var failedAttempts by mutableStateOf(0)
        private set
    var lockoutUntil by mutableStateOf(0L)
        private set
    var shadeProgress by mutableStateOf(0f)
        private set
    var shadePanel by mutableStateOf(ShadePanel.NOTIFICATIONS)
    var editingTiles by mutableStateOf(false)
    var detailTile by mutableStateOf<String?>(null)
    var powerMenu by mutableStateOf(false)
    /** KeyguardTouchHandlingInteractor.isMenuVisible: the long-press "Customize lock screen" popup. */
    var lockMenuVisible by mutableStateOf(false)
    /** Bumped whenever the auto-hide timer must restart (scheduleAutomaticMenuHiding). */
    var lockMenuTimerGeneration by mutableStateOf(0)
    /** onMenuTouchGestureStarted / Ended: a finger on the popup cancels the auto-hide timer. */
    var lockMenuHeld by mutableStateOf(false)
    fun showLockMenu() { lockMenuVisible = true; lockMenuTimerGeneration++ }
    fun hideLockMenu() { lockMenuVisible = false }
    var volumePanel by mutableStateOf(false)
    var brightness by mutableStateOf(.72f)
    var adaptiveBrightness by mutableStateOf(false)
    var wifi by mutableStateOf(true)
    var mobileData by mutableStateOf(true)
    var bluetooth by mutableStateOf(false)
    var airplane by mutableStateOf(false)
    var flashlight by mutableStateOf(false)
    var dnd by mutableStateOf(false)
    var batterySaver by mutableStateOf(false)
    var autoRotate by mutableStateOf(false)
    var hotspot by mutableStateOf(false)
    var location by mutableStateOf(true)
    var screenRecording by mutableStateOf(false)
    var mediaVolume by mutableStateOf(.6f)
    var ringVolume by mutableStateOf(.75f)
    var notificationVolume by mutableStateOf(.75f)
    var callVolume by mutableStateOf(.7f)
    var assistantVolume by mutableStateOf(.6f)
    var alarmVolume by mutableStateOf(.8f)
    var ringerMode by mutableStateOf("Ring")
    var showBatteryPercentage by mutableStateOf(false)
    var mediaPlaying by mutableStateOf(false)
    var batteryPercent by mutableStateOf(94)
    var charging by mutableStateOf(false)
    var showNotificationContent by mutableStateOf(true)
    var gestureNavigation by mutableStateOf(true)
    var fontScale by mutableStateOf(1f)
    var displayScale by mutableStateOf(1f)
    var animationScale by mutableStateOf(1f)
    var windowAnimationScale by mutableStateOf(1f)
    var transitionAnimationScale by mutableStateOf(1f)
    var deviceName by mutableStateOf("Pixel 10")
    var notificationHistoryEnabled by mutableStateOf(true)
    var removeAnimations by mutableStateOf(false)
    var highContrast by mutableStateOf(false)
    var rtl by mutableStateOf(false)
    var layoutBounds by mutableStateOf(false)
    var pointerLocation by mutableStateOf(false)
    /** Recorded developer-option toggles keyed by development_settings.xml preference keys. */
    val devToggles = mutableStateMapOf<String, Boolean>()
    val devLists = mutableStateMapOf<String, String>()
    var usbDebugging by mutableStateOf(false)
    var oemUnlocking by mutableStateOf(false)
    var keepScreenOn by mutableStateOf(false)
    var wirelessDebugging by mutableStateOf(false)
    var showTaps by mutableStateOf(false)
    var developerOptions by mutableStateOf(false)
    var buildTaps by mutableStateOf(0)
    var usbMode by mutableStateOf("No data transfer")
    var clockStyle by mutableStateOf(0)
    var timeText by mutableStateOf("9:41")
    var hourText by mutableStateOf("9")
    var carrierName by mutableStateOf("T-Mobile")
    var minuteText by mutableStateOf("41")
    var dateText by mutableStateOf("Monday, December 14")
    var shortDateText by mutableStateOf("Mon, Dec 14")
    var alwaysOn by mutableStateOf(false)
    var toast by mutableStateOf<String?>(null)
    // Reference default tiles (API 36 QS capture): Internet/Bluetooth/Flashlight/Modes/Alarm/Airplane/Device controls/Wallet.
    val tiles = mutableStateListOf("internet", "bluetooth", "flashlight", "dnd", "alarm", "airplane", "device", "wallet")
    /** Next alarm label synced from the Clock app state (HuiPhoneRoot.updateClock); null = none set. */
    var nextAlarmText by mutableStateOf<String?>(null)
    val compactTiles = mutableStateListOf<String>()
    val notifications = mutableStateListOf(
        PhoneNotification("message-1", "messages", "Messages", "chat_bubble", "Alex", "Are we still meeting at 6?", NotificationKind.MESSAGE),
        PhoneNotification("calendar-1", "calendar", "Calendar", "calendar_month", "Design review", "Today · 10:00–10:30"),
    )
    var headsUp by mutableStateOf<PhoneNotification?>(null)
        private set
    private var headsUpUntil = 0L
    private val snoozed = mutableMapOf<String, Pair<PhoneNotification, Long>>()
    val effectiveAnimationScale get() = if (removeAnimations) 0f else animationScale

    fun openShade(panel: ShadePanel) { shadePanel = panel; shadeProgress = 1f; editingTiles = false }
    fun beginShade(xFraction: Float) {
        shadePanel = if (xFraction >= ShadeConfig.InvocationGestureSplitRatio) ShadePanel.QUICK_SETTINGS else ShadePanel.NOTIFICATIONS
        shadeProgress = .01f; shadeDragFromOpen = false; shadeSettleTarget = null
    }
    fun dragShade(delta: Float) { shadeSettleTarget = null; shadeProgress = (shadeProgress + delta).coerceIn(0f, 1f) }
    /** Set when the shade drag started from the open shade (closing swipe); false for the status-bar pull-down. */
    var shadeDragFromOpen by mutableStateOf(false)
    /** Gesture settle target (0 or 1) the UI animates [shadeProgress] to over the transition tween; null when not settling. */
    var shadeSettleTarget by mutableStateOf<Float?>(null)
        private set

    /**
     * SceneTransitionLayout commit rule (`SceneSwipeCommit`): the shade distance is the layout height (DefaultSwipeDistance);
     * [velocityPx] is px/s, positive = down. Defaults are the Pixel 10 reference (2424px tall, 2.625 density).
     */
    fun shadeShouldOpen(velocityPx: Float = 0f, distancePx: Float = 2424f, density: Float = 2.625f): Boolean =
        if (!shadeDragFromOpen) SceneSwipeCommit.shouldCommit(shadeProgress * distancePx, distancePx, velocityPx, density)
        else !SceneSwipeCommit.shouldCommit(-(1f - shadeProgress) * distancePx, -distancePx, velocityPx, density)
    fun settleShade(velocityPx: Float = 0f, distancePx: Float = 2424f, density: Float = 2.625f) {
        shadeProgress = if (shadeShouldOpen(velocityPx, distancePx, density)) 1f else 0f
        shadeDragFromOpen = false
        if (shadeProgress == 0f) { editingTiles = false; detailTile = null }
    }
    /** Gesture end: animate to the committed end state (the UI drives [shadeProgress] and calls [finishShadeSettle]). */
    fun settleShadeAnimated(velocityPx: Float, distancePx: Float, density: Float) {
        shadeSettleTarget = if (shadeShouldOpen(velocityPx, distancePx, density)) 1f else 0f
        shadeDragFromOpen = false
    }
    fun setShadeProgressForAnimation(value: Float) { shadeProgress = value }
    fun finishShadeSettle() {
        shadeSettleTarget = null
        if (shadeProgress == 0f) { editingTiles = false; detailTile = null }
    }
    fun closeShade() { shadeProgress = 0f; editingTiles = false; detailTile = null }
    fun hideHeadsUp() { headsUp = null }
    fun lock(sleep: Boolean = false) {
        locked = true; awake = !sleep; bouncer = false; credentialInput = ""; credentialError = null; credentialErrorSecondary = null
        closeShade(); powerMenu = false; volumePanel = false
    }
    /** True when the screen was woken from the always-on display, so the clock axes animate AOD -> lockscreen. */
    var aodWake by mutableStateOf(false)
    fun wake() { aodWake = alwaysOn && !awake; awake = true }
    fun requestUnlock() {
        if (securityMode == SecurityMode.SWIPE) unlock() else { bouncer = true; credentialInput = ""; credentialError = null; credentialErrorSecondary = null }
    }
    private fun unlock() { locked = false; awake = true; bouncer = false; credentialInput = ""; credentialError = null; credentialErrorSecondary = null; failedAttempts = 0; lockoutUntil = 0L }
    fun addPatternPoint(point: Int) {
        if (point !in 1..9 || securityMode != SecurityMode.PATTERN) return
        val points = credentialInput.split('-').mapNotNull(String::toIntOrNull).toMutableList()
        if (point in points) return
        points.lastOrNull()?.let { previous ->
            val x = (previous - 1) % 3 + (point - 1) % 3
            val y = (previous - 1) / 3 + (point - 1) / 3
            if (x % 2 == 0 && y % 2 == 0) {
                val middle = y / 2 * 3 + x / 2 + 1
                if (middle !in points) points.add(middle)
            }
        }
        points.add(point)
        credentialInput = points.joinToString("-")
    }
    private fun bouncerMethod() = when (securityMode) {
        SecurityMode.PATTERN -> BouncerContentTokens.Method.PATTERN
        SecurityMode.PASSWORD -> BouncerContentTokens.Method.PASSWORD
        else -> BouncerContentTokens.Method.PIN
    }
    private fun showLockout(seconds: Long) {
        val message = BouncerContentTokens.lockoutMessage(bouncerMethod(), seconds)
        credentialError = message.primary; credentialErrorSecondary = message.secondary
    }
    fun submitCredential(nowMillis: Long = System.nanoTime() / 1_000_000): Boolean {
        if (nowMillis < lockoutUntil) { showLockout((lockoutUntil - nowMillis) / 1000 + 1); return false }
        val expected = when (securityMode) { SecurityMode.PIN -> "1234"; SecurityMode.PATTERN -> "1-2-3-6-9"; SecurityMode.PASSWORD -> "android"; SecurityMode.SWIPE -> "" }
        if (credentialInput == expected) { unlock(); return true }
        if (securityMode == SecurityMode.PATTERN && credentialInput.split('-').size < BouncerContentTokens.MIN_PATTERN_LENGTH) {
            // AuthenticationInteractor.shouldSkipAuthenticationAttempt: a too-short pattern is SKIPPED (no failed attempt, no lockout) but
            // BouncerInteractor still emits onIncorrectBouncerInput, so the incorrect-pattern message shows.
            credentialInput = ""; credentialError = BouncerContentTokens.incorrectInputMessage(bouncerMethod()); credentialErrorSecondary = null
            return false
        }
        failedAttempts++
        credentialInput = ""
        if (failedAttempts % 5 == 0) { lockoutUntil = nowMillis + 30_000; showLockout(30) }
        else { credentialError = BouncerContentTokens.incorrectInputMessage(bouncerMethod()); credentialErrorSecondary = null }
        return false
    }
    fun back(): Boolean = when {
        detailTile != null -> { detailTile = null; true }
        powerMenu -> { powerMenu = false; true }
        volumePanel -> { volumePanel = false; true }
        editingTiles -> { editingTiles = false; true }
        shadeProgress > 0f -> { closeShade(); true }
        bouncer -> { bouncer = false; credentialInput = ""; true }
        locked -> true
        else -> false
    }
    fun tileActive(id: String): Boolean = when (id) {
        "internet" -> wifi || (mobileData && !airplane); "bluetooth" -> bluetooth; "flashlight" -> flashlight
        "dnd" -> dnd; "airplane" -> airplane; "battery" -> batterySaver; "dark" -> darkTheme
        "rotate" -> autoRotate; "hotspot" -> hotspot; "location" -> location; "record" -> screenRecording
        "volume" -> ringerMode == "Ring"; else -> false
    }
    fun toggleTile(id: String) {
        when (id) {
            "internet" -> wifi = !wifi; "bluetooth" -> bluetooth = !bluetooth; "flashlight" -> flashlight = !flashlight
            "dnd" -> dnd = !dnd; "airplane" -> airplane = !airplane; "battery" -> batterySaver = !batterySaver
            "dark" -> darkTheme = !darkTheme; "rotate" -> autoRotate = !autoRotate; "hotspot" -> hotspot = !hotspot
            "location" -> location = !location; "record" -> { if (screenRecording) screenRecording = false else detailTile = id }
            "volume" -> volumePanel = true
            "alarm", "device", "wallet" -> detailTile = id
        }
    }
    fun moveTile(id: String, delta: Int) {
        val from = tiles.indexOf(id); if (from < 0) return
        val to = (from + delta).coerceIn(0, tiles.lastIndex)
        if (from != to) { tiles.removeAt(from); tiles.add(to, id) }
    }
    fun postNotification(notification: PhoneNotification, now: Long = System.nanoTime() / 1_000_000) {
        notifications.removeAll { it.id == notification.id }
        val deferred = snoozed[notification.id]
        if (deferred != null && now < deferred.second) {
            snoozed[notification.id] = notification to deferred.second
            return
        }
        snoozed.remove(notification.id)
        notifications.add(0, notification)
        if (!notification.silent && !dnd) {
            headsUp = notification
            headsUpUntil = now + 5_000
        }
    }

    fun snoozeNotification(id: String, now: Long = System.nanoTime() / 1_000_000) {
        val notification = notifications.firstOrNull { it.id == id && !it.ongoing } ?: return
        snoozed[id] = notification to (now + 60_000)
        dismissNotification(id)
    }

    fun tickNotifications(now: Long = System.nanoTime() / 1_000_000) {
        if (headsUp != null && now >= headsUpUntil) headsUp = null
        val due = snoozed.values.filter { it.second <= now }.map { it.first }
        for (notification in due) postNotification(notification, now)
    }

    fun dismissNotification(id: String) {
        notifications.removeAll { it.id == id && !it.ongoing }
        if (headsUp?.id == id) headsUp = null
    }
    fun clearNotifications() {
        notifications.removeAll { !it.ongoing }
        headsUp = null
    }
    /**
     * AOSP BuildNumberPreferenceController tap sequence (packages/apps/Settings,
     * strings `show_dev_countdown` / `show_dev_on` / `show_dev_already`).
     * Seven taps enable developer options; every tap shows a toast.
     */
    /**
     * Manual-clock override for Settings > Date & time. When set, the shared
     * preview clock ticks forward from [manualClockBase] instead of the host
     * clock, so status bar, lockscreen, widgets and apps all follow it.
     */
    var manualClockBase by mutableStateOf<java.time.LocalDateTime?>(null)
        private set
    private var manualClockSetAtNanos = 0L
    val manualClockActive: Boolean get() = manualClockBase != null
    fun effectiveNow(fallback: java.time.LocalDateTime): java.time.LocalDateTime =
        manualClockBase?.let { it.plusNanos(System.nanoTime() - manualClockSetAtNanos) } ?: fallback
    fun setManualClock(time: java.time.LocalDateTime) {
        manualClockBase = time
        manualClockSetAtNanos = System.nanoTime()
    }
    fun clearManualClock() { manualClockBase = null }

    fun tapBuild() {
        if (developerOptions) { toast = "No need, you are already a developer."; return }
        buildTaps++
        val remaining = 7 - buildTaps
        when {
            remaining <= 0 -> { developerOptions = true; toast = "You are now a developer!" }
            remaining == 1 -> toast = "You are now 1 step away from being a developer."
            else -> toast = "You are now $remaining steps away from being a developer."
        }
    }
}
