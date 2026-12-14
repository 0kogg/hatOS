package com.hui.api

import androidx.compose.runtime.Stable

enum class RadioTech(
    val shortBadge: String,
    val displayLabel: String,
    val baseMbpsDown: Float,
    val baseMbpsUp: Float,
    val baseLatencyMs: Int,
) {
    FIVE_G("5G", "5G (Massive MIMO)", 485f, 92f, 14),
    LTE("LTE", "LTE (Sector)", 118f, 28f, 31),
    THREE_G("3G", "3G (Copper)", 12.4f, 2.8f, 84),
    SOS("SOS", "SOS (Emergency only)", 0f, 0f, 999),
    NONE("", "No service", 0f, 0f, 999),
}

data class NeighborCellInfo(
    val tech: RadioTech,
    val band: String,
    val pci: Int,
    val rsrpDbm: Int,
    val azimuthDeg: Int,
    val towerName: String,
)

@Stable
data class TelecomSnapshot(
    val simPresent: Boolean = true,
    val simNumber: String = "+1 (555) 014-8892",
    val carrier: String = "HelloNet",
    val tech: RadioTech = RadioTech.FIVE_G,
    val preferredTech: RadioTech = RadioTech.FIVE_G,
    val signalBars: Int = 4,
    val mobileDataEnabled: Boolean = true,
    val wifiConnected: Boolean = true,
    val wifiSsid: String = "Spawn_WiFi_6",
    val bluetoothOn: Boolean = true,
    val bluetoothDevice: String = "Moto Buds+",
    val roaming: Boolean = false,
    val airplaneMode: Boolean = false,
    val dataUsedMb: Int = 2480,
    val dataCapMb: Int = 20480,
    val servingTower: String = "Hello Tower #04 (Sector A)",
    val servingPci: Int = 214,
    val servingBand: String = "n78 (3500 MHz)",
    val lockedBand: String? = null,
    val rsrpDbm: Int = -78,
    val sectorAzimuthDeg: Int = 135,
    val neighbors: List<NeighborCellInfo> = listOf(
        NeighborCellInfo(RadioTech.FIVE_G, "n78 · 3500", 215, -86, 255, "Hello Tower #04 (Sector B)"),
        NeighborCellInfo(RadioTech.LTE, "B3 · 1800", 109, -91, 40, "North Ridge Repeater"),
        NeighborCellInfo(RadioTech.THREE_G, "B8 · 900", 42, -98, 310, "Old Harbor Mast"),
    ),
) {
    val hasVoiceService: Boolean
        get() = !airplaneMode && simPresent && tech != RadioTech.NONE && tech != RadioTech.SOS

    val sosOnly: Boolean
        get() = !airplaneMode && tech == RadioTech.SOS

    val hasData: Boolean
        get() = !airplaneMode && (wifiConnected || (mobileDataEnabled && hasVoiceService))

    val effectiveStatusLabel: String
        get() = when {
            airplaneMode -> "Airplane mode"
            !simPresent -> "No SIM card"
            tech == RadioTech.NONE -> "No service"
            tech == RadioTech.SOS -> "Emergency calls only"
            roaming -> "$carrier · Roaming · ${tech.shortBadge}"
            else -> "$carrier · ${tech.shortBadge}"
        }

    fun computedRsrpDbm(): Int {
        if (airplaneMode || tech == RadioTech.NONE) return -140
        val base = when (signalBars.coerceIn(0, 4)) {
            4 -> -74
            3 -> -86
            2 -> -97
            1 -> -108
            else -> -121
        }
        return if (tech == RadioTech.SOS) base - 8 else base
    }
}

interface TelecomActions {
    fun setTech(tech: RadioTech)
    fun setPreferredTech(tech: RadioTech)
    fun setCarrier(carrier: String)
    fun setSignalBars(bars: Int)
    fun setMobileData(enabled: Boolean)
    fun setWifi(connected: Boolean, ssid: String? = null)
    fun setBluetooth(enabled: Boolean)
    fun setRoaming(roaming: Boolean)
    fun setAirplaneMode(enabled: Boolean)
    fun lockBand(band: String?)
}
