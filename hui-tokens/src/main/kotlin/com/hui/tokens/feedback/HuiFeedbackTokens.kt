/*
 * Copyright (C) 2018-2026 The Android Open Source Project
 * Modified for HUI OS (`:hui-tokens`).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.hui.tokens.feedback

import java.io.File

/**
 * Exact AOSP haptic & sound constants from:
 * - `frameworks/base/core/java/android/os/VibrationEffect.java` (`android17-qpr2-release`)
 * - `frameworks/base/core/java/android/view/HapticFeedbackConstants.java` (`android17-qpr2-release`)
 * - `frameworks/base/data/sounds/effects/` (`Lock.ogg`, `Unlock.ogg`, `ChargingStarted.ogg`, etc.)
 */
object VibrationEffectIds {
    const val EFFECT_CLICK = 0
    const val EFFECT_DOUBLE_CLICK = 1
    const val EFFECT_TICK = 2
    const val EFFECT_THUD = 3
    const val EFFECT_POP = 4
    const val EFFECT_HEAVY_CLICK = 5
    const val EFFECT_TEXTURE_TICK = 21
}

object HapticConstants {
    const val LONG_PRESS = 0
    const val KEYBOARD_TAP = 3
    const val CLOCK_TICK = 4
    const val CONTEXT_CLICK = 6
    const val KEYBOARD_RELEASE = 7
    const val GESTURE_START = 12
    const val GESTURE_END = 13
    const val CONFIRM = 16
    const val REJECT = 17
    const val GESTURE_THRESHOLD_ACTIVATE = 23
    const val GESTURE_THRESHOLD_DEACTIVATE = 24
    const val LONG_PRESS_POWER_BUTTON = 10003
}

enum class SystemSoundAsset(val filename: String) {
    LOCK("Lock.ogg"),
    UNLOCK("Unlock.ogg"),
    TICK("Effect_Tick.ogg"),
    CHARGING_STARTED("ChargingStarted.ogg"),
    WIRELESS_CHARGING("WirelessChargingStarted_48k.ogg"),
    CAMERA_SHUTTER("camera_click_48k.ogg"),
    IN_CALL_NOTIFICATION("InCallNotification.ogg"),
    LOW_BATTERY("LowBattery_48k.ogg"),
    ;

    fun resolveExtractedFile(rootDir: File? = null): File {
        if (rootDir != null) return File(rootDir, filename)
        val local = File("extracted/sounds")
        if (local.exists()) return File(local, filename)
        val parent = File("../extracted/sounds")
        return File(parent, filename)
    }
}
