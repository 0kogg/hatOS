package com.hui.tokens.keyguard

/**
 * Lockscreen indication-area strings (en-US).
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 *  - `packages/SystemUI/res-keyguard/values/strings.xml`: `keyguard_plugged_in` ("%s • Charging"), `keyguard_plugged_in_charging_fast`,
 *    `keyguard_plugged_in_charging_slowly`, `keyguard_plugged_in_wireless`, `keyguard_charged` ("Charged");
 *  - `packages/SystemUI/res/values/strings.xml`: `keyguard_unlock` ("Swipe up to open"), `keyguard_retry` ("Swipe up to try again").
 */
object KeyguardIndicationTokens {
    const val UNLOCK_HINT = "Swipe up to open"      // keyguard_unlock; shown transiently by KeyguardIndicationController (duration not resolved)
    const val RETRY_HINT = "Swipe up to try again"  // keyguard_retry

    enum class ChargeSpeed { SLOW, REGULAR, FAST }

    /** Charging indication text, or null when nothing is plugged in (the idle indication area is empty). */
    fun chargingText(charging: Boolean, percent: Int, wireless: Boolean = false, speed: ChargeSpeed = ChargeSpeed.REGULAR): String? {
        if (!charging) return null
        if (percent >= 100) return "Charged"
        val p = "$percent%"
        return when {
            wireless -> "$p • Charging wirelessly"
            speed == ChargeSpeed.FAST -> "$p • Charging rapidly"
            speed == ChargeSpeed.SLOW -> "$p • Charging slowly"
            else -> "$p • Charging"
        }
    }
}
