package com.hui.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.hui.api.HuiAppSpec
import com.hui.api.ModuleHandle
import com.hui.api.ModuleManifest
import com.hui.api.ModulePermission
import com.hui.api.QuickTileSpec
import com.hui.api.RadioTech
import com.hui.api.TelecomActions
import com.hui.api.TelecomSnapshot
import com.hui.theme.IconMaskShape
import com.hui.theme.M3SeedEngine
import com.hui.theme.MotionFlavor

enum class BootMode {
    NORMAL,
    BOOTLOADER,
    RECOVERY,
}

enum class OsSurface {
    LOCK,
    HOME,
    DRAWER,
    APP,
}

enum class NavBarMode(val label: String) {
    GESTURE("Gesture navigation"),
    THREE_BUTTON("3-button navigation"),
}

enum class SoundMode(val label: String, val iconName: String) {
    RING("Ring", "notifications"),
    VIBRATE("Vibrate", "vibration"),
    SILENT("Silent", "volume_off"),
}

enum class CallPhase {
    RINGING,
    ACTIVE,
}

data class ActiveCallState(
    val number: String,
    val callerName: String,
    val phase: CallPhase,
    val sos: Boolean,
    val muted: Boolean = false,
    val speaker: Boolean = false,
)

data class OsNotification(
    val id: String,
    val appId: String,
    val appTitle: String,
    val iconName: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val unread: Boolean = true,
)

data class SmsMessageItem(
    val fromMe: Boolean,
    val text: String,
    val timeLabel: String,
    val error: Boolean = false,
)

data class SmsThread(
    val id: String,
    val peerName: String,
    val peerNumber: String,
    val avatarColorHex: Long,
    val unread: Boolean,
    val messages: List<SmsMessageItem>,
)

data class ContactEntry(
    val name: String,
    val number: String,
    val avatarColorHex: Long,
    val favorite: Boolean = false,
)

data class CallLogEntry(
    val name: String,
    val number: String,
    val direction: String,
    val missed: Boolean,
    val timeLabel: String,
)

data class RootPromptState(
    val appId: String,
    val appTitle: String,
    val reason: String,
    val onDecision: (granted: Boolean, always: Boolean) -> Unit,
)

data class SuLogEntry(
    val appTitle: String,
    val status: String,
    val timeLabel: String,
)

data class TerminalLine(
    val text: String,
    val isCommand: Boolean = false,
    val isError: Boolean = false,
)

data class AlarmItem(
    val id: String,
    val timeText: String,
    val label: String,
    val enabled: Boolean,
)

enum class WallpaperPreset(val title: String, val accent: Color, val darkBase: Boolean) {
    OCEAN_PLUME("Ocean Plume", Color(0xFF0B57D0), false),
    COBALT_SILK("Cobalt Silk", Color(0xFF1D4ED8), true),
    TERRACOTTA_DUNE("Terracotta Dune", Color(0xFFB45339), false),
    MIDNIGHT_AURORA("Midnight Aurora", Color(0xFF0F766E), true),
}

data class KeepNoteItem(
    val id: String,
    val title: String,
    val body: String,
    val colorHex: Long,
)

@Stable
class HuiOsState : TelecomActions {
    var screenAwake by mutableStateOf(true)
    var bootMode by mutableStateOf(BootMode.NORMAL)
    var surface by mutableStateOf(OsSurface.LOCK)
    var activeAppId by mutableStateOf("settings")
    val recentApps = mutableStateListOf("settings", "messages", "dialer", "clock")

    var shadeExpanded by mutableStateOf(false)
    var shadeDragProgress by mutableStateOf(0f) // 0f closed .. 1f expanded (continuous top-pull / swipe-up)
    var qsEditMode by mutableStateOf(false)
    val activeQsTileIds = mutableStateListOf(
        "internet", "bluetooth", "mobile_data", "sound", "torch", "airplane",
        "battery_saver", "hotspot", "dnd", "location", "dark_mode", "root",
    )
    var recentsOpen by mutableStateOf(false)
    var powerMenuOpen by mutableStateOf(false)
    var easterEggOpen by mutableStateOf(false)
    var androidVersionTaps by mutableStateOf(0)

    // Gesture visual telemetry (predictive edge-back, bottom-bar lift/scrub, lock unlock)
    var edgeBackProgress by mutableStateOf(0f)
    var edgeBackFromLeft by mutableStateOf(true)
    var homeGestureProgress by mutableStateOf(0f)
    var horizontalScrubDeltaPx by mutableStateOf(0f)
    var lockUnlockProgress by mutableStateOf(0f)
    var launcherPopupAppId by mutableStateOf<String?>(null)

    // Theme & Display
    var wallpaperPreset by mutableStateOf(WallpaperPreset.OCEAN_PLUME)
    var seedColor by mutableStateOf(M3SeedEngine.presets.first().color)
    var darkTheme by mutableStateOf(false)
    var carrierTint by mutableStateOf(false)
    var themedIcons by mutableStateOf(false)
    var motionFlavor by mutableStateOf(MotionFlavor.EXPRESSIVE)
    var iconShape by mutableStateOf(IconMaskShape.SQUIRCLE)
    var navMode by mutableStateOf(NavBarMode.GESTURE)
    var brightness by mutableStateOf(0.84f)
    var ringVolume by mutableStateOf(0.75f)
    var mediaVolume by mutableStateOf(0.65f)
    var alarmVolume by mutableStateOf(0.85f)
    var mediaPlaying by mutableStateOf(true)
    var batteryPct by mutableStateOf(94)
    var batterySaver by mutableStateOf(false)
    var adaptiveBattery by mutableStateOf(true)
    var charging by mutableStateOf(false)
    var torchOn by mutableStateOf(false)
    var soundMode by mutableStateOf(SoundMode.RING)
    var hapticsEnabled by mutableStateOf(true)
    var refreshRateHz by mutableStateOf(120)
    var useClassicSignalTriangle by mutableStateOf(true)
    var useUprightBattery by mutableStateOf(false)
    var locationEnabled by mutableStateOf(true)
    var dndEnabled by mutableStateOf(false)
    var nightLightEnabled by mutableStateOf(false)
    var autoRotateEnabled by mutableStateOf(true)
    var nfcEnabled by mutableStateOf(true)
    var batteryShareEnabled by mutableStateOf(false)
    var nearbyShareEnabled by mutableStateOf(false)
    var screenRecordActive by mutableStateOf(false)

    // Bootloader & Systemless Root
    var devOptionsUnlocked by mutableStateOf(false)
    var devOptionsEnabled by mutableStateOf(true)
    var buildNumberTaps by mutableStateOf(0)
    var oemUnlockAllowed by mutableStateOf(false)
    var usbDebugging by mutableStateOf(false)
    var showLayoutBounds by mutableStateOf(false)
    var animationScale by mutableStateOf(1f)
    var bootloaderUnlocked by mutableStateOf(false)
    var fastbootIndex by mutableStateOf(0)
    var fastbootConfirmUnlock by mutableStateOf(false)
    var recoveryIndex by mutableStateOf(0)
    var recoveryOutput by mutableStateOf("Ready. Verified Boot: enforcing")

    var rootEnabled by mutableStateOf(false)
    var rootSafeMode by mutableStateOf(false)
    val rootGrantedApps = mutableStateListOf<String>()
    val suLogs = mutableStateListOf<SuLogEntry>()
    var rootPrompt by mutableStateOf<RootPromptState?>(null)

    // Settings navigation & AOSP network prefs
    var settingsSubPage by mutableStateOf<String?>(null)
    var settingsSearchQuery by mutableStateOf("")
    var settingsAppInfoId by mutableStateOf<String?>(null)
    var privateDnsMode by mutableStateOf("Automatic")
    var dataSaver by mutableStateOf(false)
    var hotspotOn by mutableStateOf(false)

    // CelsoAzevedo BigKaka AGC 9.6 / Pixel Camera Mod state
    var gcamMode by mutableStateOf("Camera")
    var gcamZoom by mutableStateOf("1x")
    var gcamHdrMode by mutableStateOf("HDR++") // Off, HDR+, HDR++
    var gcamAwbEnabled by mutableStateOf(true)
    var gcamRawEnabled by mutableStateOf(false)
    var gcamGridEnabled by mutableStateOf(true)
    var gcamFlashMode by mutableStateOf("Auto")
    var gcamConfigXml by mutableStateOf("AmiX-AGC-9.6-v1.0.agc")
    var gcamProfile by mutableStateOf("Main-Bright")
    var gcamWatermarkEnabled by mutableStateOf(true)
    var gcamProMode by mutableStateOf(false)
    var gcamManualFocus by mutableStateOf(0.55f)
    var gcamLut by mutableStateOf("Natural")
    var gcamEvOffset by mutableStateOf(0f)
    var gcamShotsTaken by mutableStateOf(12)
    var gcamSettingsOpen by mutableStateOf(false)

    // Keep / Notes & Recorder state
    val notes = mutableStateListOf(
        KeepNoteItem("k1", "HUI Port Checklist", "Port InfiniteTile, PlatformSlider, Spa Settings, AGC 9.6", 0xFFFEF3C7),
        KeepNoteItem("k2", "Tower #04 Coordinates", "Sector A · Azimuth 135° · n78 3500 MHz", 0xFFDCFCE7),
    )
    var recordingActive by mutableStateOf(false)
    var recordingSec by mutableStateOf(0)
    var photosSelectedIndex by mutableStateOf<Int?>(null)
    var browserUrl by mutableStateOf("https://hui.prototype.local/aosp-port")

    // Heads-up notification & snackbar banner
    var headsUpNotification by mutableStateOf<OsNotification?>(null)
    var snackbarMessage by mutableStateOf<String?>(null)

    // Telecom live snapshot
    var telecom by mutableStateOf(TelecomSnapshot())
        private set

    // Apps / Notifications / Messages / Calls
    val notifications = mutableStateListOf<OsNotification>()
    val smsThreads = mutableStateListOf<SmsThread>()
    var activeSmsThreadId by mutableStateOf<String?>(null)
    var messagesSearchQuery by mutableStateOf("")
    var messagesNewChatPicker by mutableStateOf(false)

    var dialNumber by mutableStateOf("")
    var dialerTab by mutableStateOf(1) // 0=Favorites, 1=Recents, 2=Contacts
    var dialpadSheetOpen by mutableStateOf(false)
    var dialerSearchQuery by mutableStateOf("")
    var selectedContact by mutableStateOf<ContactEntry?>(null)
    val contacts = mutableStateListOf<ContactEntry>()
    val callHistory = mutableStateListOf<CallLogEntry>()
    var activeCall by mutableStateOf<ActiveCallState?>(null)

    // Calculator live state (ExactCalculator style)
    var calcDisplay by mutableStateOf("0")
    var calcFormula by mutableStateOf("")
    var calcPendingOp by mutableStateOf<String?>(null)
    var calcLeftOperand by mutableStateOf<Double?>(null)
    var calcResetOnNextDigit by mutableStateOf(false)
    var calcSciOpen by mutableStateOf(false)
    var calcDegMode by mutableStateOf(true)

    // DeskClock live state
    var clockTab by mutableStateOf(0) // 0=Alarm, 1=Clock, 2=Timer, 3=Stopwatch
    val alarms = mutableStateListOf(
        AlarmItem("a1", "07:00", "Mon–Fri · Gentle Breeze", true),
        AlarmItem("a2", "08:30", "Weekend", false),
    )
    var stopwatchRunning by mutableStateOf(false)
    var stopwatchMillis by mutableStateOf(0L)
    val stopwatchLaps = mutableStateListOf<String>()
    var timerTotalSec by mutableStateOf(300)
    var timerRemainingSec by mutableStateOf(300)
    var timerRunning by mutableStateOf(false)

    // DocumentsUI Files folder path
    var filesFolder by mutableStateOf<String?>(null)
    var filesCategoryFilter by mutableStateOf("All")

    // Speedtest state
    var speedTesting by mutableStateOf(false)
    var measuredDownMbps by mutableStateOf(482.6f)
    var measuredUpMbps by mutableStateOf(91.4f)
    var measuredPingMs by mutableStateOf(14)

    // Terminal & Root tabs
    val terminalLines = mutableStateListOf<TerminalLine>()
    var rootTab by mutableStateOf(0)

    // Registered Modules
    val modules = mutableStateListOf<ModuleHandle>()

    // Stress-test fixture mode
    var fixtureMode by mutableStateOf("demo")

    private val appScreens = linkedMapOf<String, HuiAppSpec>()
    private val customQuickTiles = mutableStateListOf<QuickTileSpec>()

    init {
        installDefaultModules()
        loadFixture("demo")
    }

    fun registerApp(spec: HuiAppSpec) {
        appScreens[spec.id] = spec
    }

    fun registerQuickTile(tile: QuickTileSpec) {
        customQuickTiles.removeAll { it.id == tile.id }
        customQuickTiles.add(tile)
    }

    fun allApps(): List<HuiAppSpec> = appScreens.values.toList()

    fun dockApps(): List<HuiAppSpec> = appScreens.values.filter { it.inDock }.take(4)

    fun customTiles(): List<QuickTileSpec> = customQuickTiles

    fun appSpec(id: String): HuiAppSpec? = appScreens[id]

    fun effectiveSeedColor(): Color {
        if (!carrierTint || telecom.tech == RadioTech.NONE) return seedColor
        return when (telecom.carrier) {
            "Redstone" -> Color(0xFFB3261E)
            "AeroTel 5G" -> Color(0xFF0F766E)
            else -> seedColor
        }
    }

    fun showSnackbar(msg: String) {
        snackbarMessage = msg
    }

    fun clearSnackbar() {
        snackbarMessage = null
    }

    fun unlockToHome() {
        screenAwake = true
        surface = OsSurface.HOME
        shadeExpanded = false
        shadeDragProgress = 0f
        lockUnlockProgress = 0f
        qsEditMode = false
        recentsOpen = false
        powerMenuOpen = false
    }

    fun openShade() {
        shadeExpanded = true
        shadeDragProgress = 1f
        launcherPopupAppId = null
    }

    fun closeShade() {
        shadeExpanded = false
        shadeDragProgress = 0f
        qsEditMode = false
    }

    fun openApp(appId: String) {
        activeAppId = appId
        settingsSubPage = null
        dialpadSheetOpen = false
        selectedContact = null
        messagesNewChatPicker = false
        filesFolder = null
        photosSelectedIndex = null
        launcherPopupAppId = null
        homeGestureProgress = 0f
        surface = OsSurface.APP
        closeShade()
        recentsOpen = false
        powerMenuOpen = false
        recentApps.remove(appId)
        recentApps.add(0, appId)
        while (recentApps.size > 6) recentApps.removeLast()
    }

    fun switchRecentByDelta(delta: Int) {
        if (recentApps.isEmpty()) return
        val curIdx = recentApps.indexOf(activeAppId).takeIf { it >= 0 } ?: 0
        val nextIdx = (curIdx + delta + recentApps.size) % recentApps.size
        openApp(recentApps[nextIdx])
    }

    fun tapAndroidVersion() {
        androidVersionTaps++
        if (androidVersionTaps >= 3) {
            androidVersionTaps = 0
            easterEggOpen = true
        }
    }

    fun goHome() {
        closeShade()
        recentsOpen = false
        powerMenuOpen = false
        easterEggOpen = false
        gcamSettingsOpen = false
        dialpadSheetOpen = false
        messagesNewChatPicker = false
        launcherPopupAppId = null
        homeGestureProgress = 0f
        if (surface != OsSurface.LOCK) {
            surface = OsSurface.HOME
        }
    }

    fun moveQsTile(id: String, delta: Int) {
        val idx = activeQsTileIds.indexOf(id)
        if (idx < 0) return
        val next = (idx + delta).coerceIn(0, activeQsTileIds.lastIndex)
        if (next != idx) {
            val item = activeQsTileIds.removeAt(idx)
            activeQsTileIds.add(next, item)
        }
    }

    fun removeQsTile(id: String) {
        if (activeQsTileIds.size > 2) activeQsTileIds.remove(id)
    }

    fun addQsTile(id: String) {
        if (!activeQsTileIds.contains(id)) activeQsTileIds.add(id)
    }

    fun resetQsTiles() {
        activeQsTileIds.clear()
        activeQsTileIds.addAll(
            listOf(
                "internet", "bluetooth", "mobile_data", "sound", "torch", "airplane",
                "battery_saver", "hotspot", "dnd", "location", "dark_mode", "root",
            ),
        )
    }

    fun dismissHeadsUp() {
        headsUpNotification = null
    }

    fun sendInlineReply(notif: OsNotification, textRaw: String) {
        val reply = textRaw.trim()
        if (reply.isEmpty()) return
        if (notif.appId == "messages") {
            val targetThread = smsThreads.firstOrNull { it.peerName == notif.title } ?: smsThreads.firstOrNull()
            if (targetThread != null) sendSms(targetThread.id, reply)
        }
        notifications.removeAll { it.id == notif.id }
        if (headsUpNotification?.id == notif.id) headsUpNotification = null
        showSnackbar("Reply sent to ${notif.title}")
    }

    fun navigateBack() {
        edgeBackProgress = 0f
        if (easterEggOpen) {
            easterEggOpen = false
            return
        }
        if (powerMenuOpen) {
            powerMenuOpen = false
            return
        }
        if (rootPrompt != null) {
            rootPrompt = null
            return
        }
        if (recentsOpen) {
            recentsOpen = false
            return
        }
        if (shadeExpanded) {
            shadeExpanded = false
            return
        }
        if (surface == OsSurface.APP) {
            if (activeAppId == "camera" && gcamSettingsOpen) {
                gcamSettingsOpen = false
                return
            }
            if (activeAppId == "dialer") {
                if (dialpadSheetOpen) {
                    dialpadSheetOpen = false
                    return
                }
                if (selectedContact != null) {
                    selectedContact = null
                    return
                }
            }
            if (activeAppId == "messages") {
                if (messagesNewChatPicker) {
                    messagesNewChatPicker = false
                    return
                }
                if (activeSmsThreadId != null) {
                    activeSmsThreadId = null
                    return
                }
            }
            if (activeAppId == "files" && filesFolder != null) {
                filesFolder = null
                return
            }
            if (activeAppId == "settings") {
                if (settingsAppInfoId != null) {
                    settingsAppInfoId = null
                    return
                }
                if (settingsSubPage != null) {
                    settingsSubPage = when (settingsSubPage) {
                        "developer" -> "system"
                        "sims", "calls_sms", "internet" -> "network"
                        "firmware" -> "about"
                        else -> null
                    }
                    return
                }
            }
            surface = OsSurface.HOME
            return
        }
        if (surface == OsSurface.DRAWER) {
            surface = OsSurface.HOME
        }
    }

    fun hwPower() {
        if (!screenAwake) {
            screenAwake = true
            return
        }
        if (bootMode != BootMode.NORMAL) {
            executeBootMenuConfirm()
            return
        }
        screenAwake = false
        shadeExpanded = false
        recentsOpen = false
        powerMenuOpen = false
        surface = OsSurface.LOCK
    }

    fun hwVolumeUp() {
        if (bootMode == BootMode.BOOTLOADER) {
            fastbootIndex = (fastbootIndex - 1 + 4) % 4
            return
        }
        if (bootMode == BootMode.RECOVERY) {
            recoveryIndex = (recoveryIndex - 1 + 4) % 4
            return
        }
        soundMode = SoundMode.RING
        ringVolume = (ringVolume + 0.1f).coerceAtMost(1f)
        showSnackbar("Ring volume ${(ringVolume * 100).toInt()}%")
    }

    fun hwVolumeDown() {
        if (bootMode == BootMode.BOOTLOADER) {
            fastbootIndex = (fastbootIndex + 1) % 4
            return
        }
        if (bootMode == BootMode.RECOVERY) {
            recoveryIndex = (recoveryIndex + 1) % 4
            return
        }
        soundMode = when (soundMode) {
            SoundMode.RING -> SoundMode.VIBRATE
            SoundMode.VIBRATE -> SoundMode.SILENT
            SoundMode.SILENT -> SoundMode.RING
        }
        showSnackbar("Sound: ${soundMode.label}")
    }

    fun enterBootloader() {
        screenAwake = true
        shadeExpanded = false
        recentsOpen = false
        powerMenuOpen = false
        fastbootConfirmUnlock = false
        fastbootIndex = 0
        bootMode = BootMode.BOOTLOADER
    }

    fun enterRecovery() {
        screenAwake = true
        shadeExpanded = false
        recentsOpen = false
        powerMenuOpen = false
        recoveryIndex = 0
        recoveryOutput = if (bootloaderUnlocked) {
            "Recovery ready · Bootloader unlocked · Safe mode: ${if (rootSafeMode) "ON" else "OFF"}"
        } else {
            "Stock Recovery · Bootloader LOCKED (Verified Boot enforcing)"
        }
        bootMode = BootMode.RECOVERY
    }

    fun executeBootMenuConfirm() {
        when (bootMode) {
            BootMode.BOOTLOADER -> {
                if (fastbootConfirmUnlock) {
                    bootloaderUnlocked = !bootloaderUnlocked
                    if (!bootloaderUnlocked) rootEnabled = false
                    fastbootConfirmUnlock = false
                    showSnackbar(if (bootloaderUnlocked) "Bootloader UNLOCKED" else "Bootloader LOCKED")
                    return
                }
                when (fastbootIndex) {
                    0 -> {
                        bootMode = BootMode.NORMAL
                        surface = OsSurface.LOCK
                    }
                    1 -> enterRecovery()
                    2 -> {
                        if (!bootloaderUnlocked && !oemUnlockAllowed) {
                            showSnackbar("Blocked: enable OEM unlocking in Developer options first")
                        } else {
                            fastbootConfirmUnlock = true
                        }
                    }
                    3 -> {
                        bootMode = BootMode.NORMAL
                        screenAwake = false
                        surface = OsSurface.LOCK
                    }
                }
            }
            BootMode.RECOVERY -> {
                when (recoveryIndex) {
                    0 -> {
                        if (!bootloaderUnlocked) {
                            recoveryOutput = "ERROR: Signature verification failed — bootloader is LOCKED."
                        } else {
                            rootEnabled = true
                            rootSafeMode = false
                            recoveryOutput = "Flashed HelloSU v2.1 systemless package OK! Reboot to activate."
                        }
                    }
                    1 -> recoveryOutput = "Wiped /cache & Dalvik ART shader cache OK."
                    2 -> {
                        rootSafeMode = !rootSafeMode
                        recoveryOutput = "Module Safe Mode -> ${if (rootSafeMode) "ENABLED (3rd-party modules bypassed)" else "DISABLED"}"
                    }
                    3 -> {
                        bootMode = BootMode.NORMAL
                        surface = OsSurface.LOCK
                    }
                }
            }
            BootMode.NORMAL -> Unit
        }
    }

    fun tapBuildNumber() {
        if (devOptionsUnlocked) {
            showSnackbar("No need, you are already a developer.")
            return
        }
        buildNumberTaps++
        val left = 7 - buildNumberTaps
        if (left <= 0) {
            devOptionsUnlocked = true
            devOptionsEnabled = true
            showSnackbar("You are now a developer!")
        } else if (left <= 4) {
            showSnackbar("You are now $left step${if (left == 1) "" else "s"} away from being a developer.")
        }
    }

    fun requestRoot(appId: String, appTitle: String, reason: String, onGranted: () -> Unit) {
        if (!rootEnabled || rootSafeMode) {
            suLogs.add(0, SuLogEntry(appTitle, "Denied (Root inactive)", "Now"))
            showSnackbar(
                if (rootSafeMode) "Root blocked: Safe mode active" else "Root access unavailable (flash HelloSU in Recovery)",
            )
            return
        }
        if (rootGrantedApps.contains(appId)) {
            suLogs.add(0, SuLogEntry(appTitle, "Allowed", "Now"))
            onGranted()
            return
        }
        rootPrompt = RootPromptState(appId, appTitle, reason) { granted, always ->
            rootPrompt = null
            if (granted) {
                if (always && !rootGrantedApps.contains(appId)) rootGrantedApps.add(appId)
                suLogs.add(0, SuLogEntry(appTitle, if (always) "Granted (Always)" else "Granted (Once)", "Now"))
                onGranted()
            } else {
                suLogs.add(0, SuLogEntry(appTitle, "Denied", "Now"))
                showSnackbar("Superuser request denied for $appTitle")
            }
        }
    }

    fun isModuleActive(id: String): Boolean {
        if (rootSafeMode) return false
        val m = modules.firstOrNull { it.manifest.id == id } ?: return false
        if (!m.enabled || m.crashed) return false
        if (m.manifest.requiresRoot && !rootEnabled) return false
        return true
    }

    fun toggleModule(id: String) {
        val idx = modules.indexOfFirst { it.manifest.id == id }
        if (idx < 0) return
        val cur = modules[idx]
        if (cur.manifest.requiresRoot && !rootEnabled) {
            showSnackbar("Module '${cur.manifest.name}' requires Root access")
            return
        }
        modules[idx] = cur.copy(enabled = !cur.enabled)
        showSnackbar("${cur.manifest.name}: ${if (!cur.enabled) "enabled" else "disabled"}")
    }

    fun placeCall(numberRaw: String) {
        val number = numberRaw.trim()
        if (number.isEmpty()) return
        val isEmergency = number == "911" || number == "112"
        if (telecom.airplaneMode && !isEmergency) {
            showSnackbar("Turn off Airplane mode to make a call")
            return
        }
        if (!telecom.hasVoiceService && !(telecom.sosOnly && isEmergency)) {
            showSnackbar(if (telecom.sosOnly) "Emergency calls only (SOS)" else "Mobile network not available")
            return
        }
        val matched = contacts.firstOrNull { it.number == number }
        val contactName = when {
            isEmergency -> "Emergency Services"
            matched != null -> matched.name
            number.contains("8892") -> "Dispatch Ops"
            else -> number
        }
        dialpadSheetOpen = false
        selectedContact = null
        activeCall = ActiveCallState(
            number = number,
            callerName = contactName,
            phase = CallPhase.ACTIVE,
            sos = isEmergency || telecom.sosOnly,
        )
        callHistory.add(0, CallLogEntry(contactName, number, "Outgoing", false, "Just now"))
    }

    fun triggerIncomingCall() {
        screenAwake = true
        activeCall = ActiveCallState(
            number = "+1 (555) 019-2841",
            callerName = "Maya Chen (Tower Ops)",
            phase = CallPhase.RINGING,
            sos = false,
        )
    }

    fun answerIncomingCall() {
        val cur = activeCall ?: return
        activeCall = cur.copy(phase = CallPhase.ACTIVE)
    }

    fun endCall() {
        activeCall = null
    }

    fun startOrOpenSmsThread(contact: ContactEntry) {
        messagesNewChatPicker = false
        val existing = smsThreads.firstOrNull { it.peerNumber == contact.number || it.peerName == contact.name }
        if (existing != null) {
            openSmsThread(existing.id)
            return
        }
        val newId = "t-${System.currentTimeMillis()}"
        smsThreads.add(
            0,
            SmsThread(
                id = newId,
                peerName = contact.name,
                peerNumber = contact.number,
                avatarColorHex = contact.avatarColorHex,
                unread = false,
                messages = emptyList(),
            ),
        )
        activeSmsThreadId = newId
    }

    fun sendSms(threadId: String, textRaw: String) {
        val text = textRaw.trim()
        if (text.isEmpty()) return
        val idx = smsThreads.indexOfFirst { it.id == threadId }
        if (idx < 0) return
        val blocked = telecom.airplaneMode || !telecom.hasVoiceService
        val cur = smsThreads[idx]
        smsThreads[idx] = cur.copy(
            unread = false,
            messages = cur.messages + SmsMessageItem(
                fromMe = true,
                text = text,
                timeLabel = if (blocked) "Not sent · check signal" else "Sent · ${telecom.tech.shortBadge}",
                error = blocked,
            ),
        )
        if (blocked) showSnackbar("Message not sent: no cellular service")
    }

    fun openSmsThread(threadId: String) {
        val idx = smsThreads.indexOfFirst { it.id == threadId }
        if (idx >= 0) smsThreads[idx] = smsThreads[idx].copy(unread = false)
        activeSmsThreadId = threadId
    }

    fun triggerIncomingSms() {
        screenAwake = true
        val sample = "Tower #04 handover telemetry OK · ${telecom.carrier} ${telecom.tech.shortBadge}"
        val idx = smsThreads.indexOfFirst { it.id == "t1" }
        if (idx >= 0) {
            val cur = smsThreads[idx]
            smsThreads[idx] = cur.copy(
                unread = true,
                messages = cur.messages + SmsMessageItem(fromMe = false, text = sample, timeLabel = "Now"),
            )
        }
        val notif = OsNotification(
            id = "sms-${System.currentTimeMillis()}",
            appId = "messages",
            appTitle = "Messages",
            iconName = "chat",
            title = "Maya Chen",
            body = sample,
            timeLabel = "Now",
        )
        notifications.add(0, notif)
        if (!dndEnabled && !shadeExpanded) {
            headsUpNotification = notif
        } else {
            showSnackbar("New SMS from Maya Chen")
        }
    }

    fun toggleAlarm(id: String) {
        val idx = alarms.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val cur = alarms[idx]
            alarms[idx] = cur.copy(enabled = !cur.enabled)
        }
    }

    fun calcPress(token: String) {
        when (token) {
            "AC" -> {
                calcDisplay = "0"
                calcFormula = ""
                calcPendingOp = null
                calcLeftOperand = null
                calcResetOnNextDigit = false
            }
            "⌫" -> {
                calcDisplay = if (calcDisplay.length <= 1) "0" else calcDisplay.dropLast(1)
            }
            "%" -> {
                val v = calcDisplay.toDoubleOrNull() ?: return
                calcDisplay = formatCalc(v / 100.0)
            }
            "DEG", "RAD" -> calcDegMode = !calcDegMode
            "π" -> {
                calcDisplay = formatCalc(kotlin.math.PI)
                calcResetOnNextDigit = false
            }
            "e" -> {
                calcDisplay = formatCalc(kotlin.math.E)
                calcResetOnNextDigit = false
            }
            "±" -> {
                val v = calcDisplay.toDoubleOrNull() ?: return
                calcDisplay = formatCalc(-v)
            }
            "√", "sin", "cos", "tan", "ln", "log", "x²", "1/x" -> {
                val v = calcDisplay.toDoubleOrNull() ?: return
                val rad = if (calcDegMode) Math.toRadians(v) else v
                val res = when (token) {
                    "√" -> if (v < 0) Double.NaN else kotlin.math.sqrt(v)
                    "sin" -> kotlin.math.sin(rad)
                    "cos" -> kotlin.math.cos(rad)
                    "tan" -> kotlin.math.tan(rad)
                    "ln" -> if (v <= 0) Double.NaN else kotlin.math.ln(v)
                    "log" -> if (v <= 0) Double.NaN else kotlin.math.log10(v)
                    "x²" -> v * v
                    "1/x" -> if (v == 0.0) Double.NaN else 1.0 / v
                    else -> v
                }
                calcFormula = "$token(${formatCalc(v)})"
                calcDisplay = if (res.isNaN() || res.isInfinite()) "Error" else formatCalc(res)
                calcResetOnNextDigit = true
            }
            "+", "−", "×", "÷", "^" -> {
                calcLeftOperand = calcDisplay.toDoubleOrNull() ?: 0.0
                calcPendingOp = token
                calcFormula = "${formatCalc(calcLeftOperand!!)} $token"
                calcResetOnNextDigit = true
            }
            "=" -> {
                val left = calcLeftOperand ?: return
                val right = calcDisplay.toDoubleOrNull() ?: return
                val res = when (calcPendingOp) {
                    "+" -> left + right
                    "−" -> left - right
                    "×" -> left * right
                    "÷" -> if (right == 0.0) Double.NaN else left / right
                    "^" -> Math.pow(left, right)
                    else -> right
                }
                calcFormula = "${formatCalc(left)} ${calcPendingOp.orEmpty()} ${formatCalc(right)}"
                calcDisplay = if (res.isNaN() || res.isInfinite()) "Error" else formatCalc(res)
                calcLeftOperand = null
                calcPendingOp = null
                calcResetOnNextDigit = true
            }
            "." -> {
                if (calcResetOnNextDigit) {
                    calcDisplay = "0."
                    calcResetOnNextDigit = false
                } else if (!calcDisplay.contains(".")) {
                    calcDisplay += "."
                }
            }
            else -> {
                if (calcResetOnNextDigit || calcDisplay == "0") {
                    calcDisplay = token
                    calcResetOnNextDigit = false
                } else if (calcDisplay.length < 12) {
                    calcDisplay += token
                }
            }
        }
    }

    private fun formatCalc(v: Double): String =
        if (v % 1.0 == 0.0 && v in -1e12..1e12) v.toLong().toString()
        else "%.6f".format(v).trimEnd('0').trimEnd('.')

    fun runTerminalCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        val prompt = if (rootEnabled && !rootSafeMode) "hui:/ #" else "hui:/ $"
        terminalLines.add(TerminalLine("$prompt $cmd", isCommand = true))
        val parts = cmd.split(Regex("\\s+"))
        when (parts[0].lowercase()) {
            "help" -> terminalLines.add(
                TerminalLine("Commands: help, whoami, su, netinfo, modctl list, prop, reboot bootloader, reboot recovery, clear"),
            )
            "clear" -> terminalLines.clear()
            "whoami" -> terminalLines.add(
                TerminalLine(if (rootEnabled && !rootSafeMode) "uid=0(root) · HelloSU" else "uid=10248(u0_a248) · shell"),
            )
            "su" -> {
                if (!rootEnabled) {
                    terminalLines.add(TerminalLine("su: permission denied (HelloSU not active)", isError = true))
                } else {
                    requestRoot("terminal", "Terminal", "Interactive root shell") {
                        terminalLines.add(TerminalLine("uid=0(root) gid=0(root) context=u:r:su:s0"))
                    }
                }
            }
            "netinfo" -> terminalLines.add(
                TerminalLine("Carrier=${telecom.carrier} Tech=${telecom.tech.shortBadge} Bars=${telecom.signalBars}/4 RSRP=${telecom.computedRsrpDbm()}dBm Band=${telecom.lockedBand ?: telecom.servingBand}"),
            )
            "modctl" -> {
                if (parts.getOrNull(1) == "list") {
                    for (m in modules) {
                        val st = if (isModuleActive(m.manifest.id)) "ACTIVE" else if (m.enabled) "GATED" else "OFF"
                        terminalLines.add(TerminalLine(" - ${m.manifest.id} v${m.manifest.version} [$st]"))
                    }
                } else {
                    terminalLines.add(TerminalLine("Usage: modctl list"))
                }
            }
            "prop" -> {
                terminalLines.add(TerminalLine("ro.hui.brand=HelloUI"))
                terminalLines.add(TerminalLine("ro.hui.build=HUI16.PROTO.261214"))
                terminalLines.add(TerminalLine("ro.boot.verifiedbootstate=${if (bootloaderUnlocked) "orange" else "green"}"))
                terminalLines.add(TerminalLine("ro.boot.flash.locked=${if (bootloaderUnlocked) "0" else "1"}"))
            }
            "reboot" -> when (parts.getOrNull(1)) {
                "bootloader" -> enterBootloader()
                "recovery" -> enterRecovery()
                else -> {
                    bootMode = BootMode.NORMAL
                    surface = OsSurface.LOCK
                }
            }
            else -> terminalLines.add(TerminalLine("${parts[0]}: command not found (try 'help')", isError = true))
        }
    }

    // TelecomActions overrides
    override fun setTech(tech: RadioTech) {
        telecom = telecom.copy(tech = tech, rsrpDbm = telecom.copy(tech = tech).computedRsrpDbm())
    }

    override fun setPreferredTech(tech: RadioTech) {
        telecom = telecom.copy(preferredTech = tech, tech = if (telecom.airplaneMode) telecom.tech else tech)
    }

    override fun setCarrier(carrier: String) {
        telecom = telecom.copy(carrier = carrier)
    }

    override fun setSignalBars(bars: Int) {
        val clamped = bars.coerceIn(0, 4)
        telecom = telecom.copy(signalBars = clamped, rsrpDbm = telecom.copy(signalBars = clamped).computedRsrpDbm())
    }

    override fun setMobileData(enabled: Boolean) {
        telecom = telecom.copy(mobileDataEnabled = enabled)
    }

    override fun setWifi(connected: Boolean, ssid: String?) {
        telecom = telecom.copy(wifiConnected = connected, wifiSsid = ssid ?: telecom.wifiSsid)
    }

    override fun setBluetooth(enabled: Boolean) {
        telecom = telecom.copy(bluetoothOn = enabled)
    }

    override fun setRoaming(roaming: Boolean) {
        telecom = telecom.copy(roaming = roaming)
    }

    override fun setAirplaneMode(enabled: Boolean) {
        telecom = telecom.copy(airplaneMode = enabled)
    }

    override fun lockBand(band: String?) {
        telecom = telecom.copy(lockedBand = band)
    }

    fun loadFixture(mode: String) {
        fixtureMode = mode
        notifications.clear()
        smsThreads.clear()
        contacts.clear()
        callHistory.clear()
        suLogs.clear()
        terminalLines.clear()

        contacts.addAll(
            listOf(
                ContactEntry("Maya Chen", "+1 (555) 019-2841", 0xFF1A73E8, favorite = true),
                ContactEntry("Dispatch Ops", "+1 (555) 014-8892", 0xFF0F9D58, favorite = true),
                ContactEntry("Alex Rivera", "+1 (555) 017-4402", 0xFF9334E6, favorite = true),
                ContactEntry("HelloNet Care", "611", 0xFF00897B, favorite = false),
                ContactEntry("Emergency", "911", 0xFFD93025, favorite = false),
            ),
        )

        when (mode) {
            "empty" -> {
                setCarrier("HelloNet")
                setTech(RadioTech.NONE)
                setSignalBars(0)
                setWifi(false)
                setRoaming(false)
                setAirplaneMode(false)
                terminalLines.add(TerminalLine("HUI Prototype shell ready. Type 'help'."))
            }
            "worst" -> {
                setCarrier("northwind-municipal-5g-backbone-sector-04-long-unbreakable.example")
                setTech(RadioTech.FIVE_G)
                setSignalBars(2)
                setWifi(true, "Guest_Enterprise_Ultra_Long_Access_Point_Name_09")
                setRoaming(true)
                setAirplaneMode(false)
                notifications.addAll(
                    listOf(
                        OsNotification(
                            "w1", "messages", "Messages", "chat",
                            "Dr. Alexandros Constantinopolous-Papadopoulos",
                            "Unbreakable link verify: https://hellonet.example/api/v2/handover/sector_00491928371?token=very_long_string_test",
                            "11:14",
                        ),
                        OsNotification(
                            "w2", "netmonster", "NetMonster", "cell_tower",
                            "Sector azimuth shift detected on Tower #19",
                            "Signal dropped from -74 dBm to -109 dBm on n78 during high-speed transit.",
                            "11:02",
                        ),
                    ),
                )
                smsThreads.addAll(
                    listOf(
                        SmsThread(
                            "t1",
                            "Dr. Alexandros Constantinopolous-Papadopoulos",
                            "+1 (555) 019-2841",
                            0xFFE8710A,
                            true,
                            listOf(
                                SmsMessageItem(false, "Checking very long unbreakable token https://hui.example/0123456789abcdef0123456789abcdef", "11:14"),
                                SmsMessageItem(true, "Received on 5G sector #4 — checking layout wrap cleanly.", "11:15"),
                            ),
                        ),
                        SmsThread(
                            "t2",
                            "W",
                            "+1 (555) 010-0001",
                            0xFF9334E6,
                            false,
                            listOf(SmsMessageItem(false, "One-letter contact check.", "09:40")),
                        ),
                    ),
                )
                callHistory.addAll(
                    listOf(
                        CallLogEntry("Dr. Alexandros Constantinopolous-Papadopoulos", "+1 (555) 019-2841", "Missed", true, "10:58"),
                        CallLogEntry("W", "+1 (555) 010-0001", "Outgoing", false, "Yesterday"),
                    ),
                )
            }
            else -> {
                setCarrier("HelloNet")
                setTech(RadioTech.FIVE_G)
                setSignalBars(4)
                setWifi(true, "Spawn_WiFi_6")
                setRoaming(false)
                setAirplaneMode(false)
                notifications.addAll(
                    listOf(
                        OsNotification("n1", "messages", "Messages", "chat", "Maya Chen", "Tower #04 Sector A online — speed looks great", "11:14"),
                        OsNotification("n2", "netmonster", "NetMonster", "cell_tower", "5G NR n78 connected", "Hello Tower #04 · -74 dBm · 485 Mbps peak", "10:50"),
                    ),
                )
                smsThreads.addAll(
                    listOf(
                        SmsThread(
                            "t1",
                            "Maya Chen",
                            "+1 (555) 019-2841",
                            0xFF1A73E8,
                            true,
                            listOf(
                                SmsMessageItem(false, "Morning! Did the new tower sector finish powering up?", "11:10"),
                                SmsMessageItem(false, "Checking handover logs from the north mast too.", "11:11"),
                                SmsMessageItem(true, "Yep — locked 4 bars on 5G n78.", "11:12"),
                                SmsMessageItem(true, "Ping is 14ms solid.", "11:13"),
                                SmsMessageItem(false, "Tower #04 Sector A online — speed looks great", "11:14"),
                            ),
                        ),
                        SmsThread(
                            "t2",
                            "HelloNet Carrier",
                            "611",
                            0xFF00897B,
                            false,
                            listOf(
                                SmsMessageItem(false, "Your 20 GB 5G Expressive plan renewed cleanly. Remaining: 17.5 GB.", "08:00"),
                            ),
                        ),
                        SmsThread(
                            "t3",
                            "Alex Rivera",
                            "+1 (555) 017-4402",
                            0xFF9334E6,
                            false,
                            listOf(
                                SmsMessageItem(true, "Are we testing HUI Prototype tonight?", "Yesterday"),
                                SmsMessageItem(false, "For sure, feels just like AOSP.", "Yesterday"),
                            ),
                        ),
                    ),
                )
                callHistory.addAll(
                    listOf(
                        CallLogEntry("Maya Chen", "+1 (555) 019-2841", "Incoming · 4m 12s", false, "10:42"),
                        CallLogEntry("Alex Rivera", "+1 (555) 017-4402", "Missed", true, "09:15"),
                        CallLogEntry("Dispatch Ops", "+1 (555) 014-8892", "Outgoing · 1m 05s", false, "Yesterday"),
                    ),
                )
            }
        }
        if (terminalLines.isEmpty()) {
            terminalLines.addAll(
                listOf(
                    TerminalLine("HUI · HelloUI Prototype 16.0 (AOSP Port · Compose + Skia)"),
                    TerminalLine("Type 'help' for built-in commands."),
                ),
            )
        }
        suLogs.add(SuLogEntry("NetMonster", "Standby", "11:00"))
    }

    private fun installDefaultModules() {
        modules.clear()
        modules.addAll(
            listOf(
                ModuleHandle(
                    ModuleManifest(
                        id = "carrier_tint_pro",
                        name = "Carrier Tint Harmonizer",
                        version = "1.2.0",
                        author = "HelloUI Labs",
                        summary = "Adapts Material You seed accents to connected cellular carrier.",
                        requiresRoot = false,
                        permissions = setOf(ModulePermission.TELECOM),
                    ),
                    enabled = true,
                ),
                ModuleHandle(
                    ModuleManifest(
                        id = "netmonster_bandlock",
                        name = "NetMonster BandLock Pro",
                        version = "2.0.4",
                        author = "RadioTeam",
                        summary = "Unlocks explicit n78 / B3 / B8 band locking and raw tower telemetry.",
                        requiresRoot = true,
                        permissions = setOf(ModulePermission.TELECOM, ModulePermission.ROOT_HOOK),
                    ),
                    enabled = true,
                ),
                ModuleHandle(
                    ModuleManifest(
                        id = "status_root_pill",
                        name = "Status Bar # Indicator",
                        version = "1.0.1",
                        author = "HelloSU",
                        summary = "Shows compact '#' badge in SystemUI status bar when systemless root is active.",
                        requiresRoot = true,
                        permissions = setOf(ModulePermission.OVERLAY, ModulePermission.ROOT_HOOK),
                    ),
                    enabled = true,
                ),
                ModuleHandle(
                    ModuleManifest(
                        id = "expressive_motion_tuner",
                        name = "Motion Physics Switcher",
                        version = "1.1.0",
                        author = "HelloUI Labs",
                        summary = "Switches global MotionScheme between Expressive overshoot and Standard damped.",
                        requiresRoot = false,
                        permissions = setOf(ModulePermission.OVERLAY),
                    ),
                    enabled = true,
                ),
            ),
        )
    }
}
