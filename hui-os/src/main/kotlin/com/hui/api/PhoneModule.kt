package com.hui.api

import androidx.compose.runtime.Composable

enum class ModulePermission {
    TELECOM,
    OVERLAY,
    LOCATION,
    CAMERA,
    MICROPHONE,
    ROOT_HOOK,
}

data class ModuleManifest(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val summary: String,
    val requiresRoot: Boolean = false,
    val permissions: Set<ModulePermission> = emptySet(),
)

data class HuiAppSpec(
    val id: String,
    val title: String,
    val iconName: String,
    val tintColorHex: Long? = null,
    val badgeCount: Int = 0,
    val inDock: Boolean = false,
    val pageIndex: Int = 0,
    val screen: @Composable () -> Unit,
)

data class QuickTileSpec(
    val id: String,
    val label: String,
    val subtitleProvider: () -> String,
    val iconName: String,
    val hasChevron: Boolean = false,
    val isActive: () -> Boolean,
    val onToggle: () -> Unit,
    val onDetail: (() -> Unit)? = null,
)

data class ModuleHandle(
    val manifest: ModuleManifest,
    val enabled: Boolean,
    val crashed: Boolean = false,
    val errorSummary: String? = null,
)
