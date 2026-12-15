package com.hui.tokens.keyguard

import kotlin.math.roundToInt

/**
 * Pure bounds math of the lockscreen scene: status bar, upper region, lock icon, lower region.
 *
 * Ported (algorithm only) from `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 * `packages/SystemUI/compose/features/src/com/android/systemui/keyguard/ui/composable/elements/`:
 *  - `LockscreenRootElementProvider.kt` (`LockscreenSceneLayout`: upper region sits between the status bar and the
 *    lock icon top; lower region is bottom-anchored below the lock icon),
 *  - `LockIconElementProvider.kt` (`rememberLockIconBounds`, non-UDFPS fallback),
 *  - `LockscreenLowerRegionElementProvider.kt` (padding, 48dp shortcuts).
 * The Pixel UDFPS sensor location comes from device overlays and is not available from AOSP; see FIDELITY.md.
 */
object KeyguardSceneLayout {
    const val LOCK_ICON_MARGIN_BOTTOM_DP = 74f // clocks/common/res/values/dimens.xml lock_icon_margin_bottom
    const val LOCK_ICON_RADIUS_DP = 36f        // LockIconElementProvider: 36.dp.roundToPx()

    data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width get() = right - left
        val height get() = bottom - top
    }

    /** Non-UDFPS lock icon bounds: centre (width/2, height - (margin + radius) * scale), radius = radius * scale. */
    fun lockIconBounds(widthPx: Int, heightPx: Int, density: Float, scaleFactor: Float = 1f): Bounds {
        val radiusPx = (LOCK_ICON_RADIUS_DP * density).roundToInt()
        val bottomPaddingPx = (LOCK_ICON_MARGIN_BOTTOM_DP * density).roundToInt()
        val cx = widthPx / 2
        val cy = (heightPx - (bottomPaddingPx + radiusPx) * scaleFactor).toInt()
        val r = (radiusPx * scaleFactor).toInt()
        return Bounds(cx - r, cy - r, cx + r, cy + r)
    }

    /** Max height of the upper region: lockIconBounds.top - statusBarHeight. */
    fun upperRegionMaxHeight(lockIcon: Bounds, statusBarHeightPx: Int): Int = (lockIcon.top - statusBarHeightPx).coerceAtLeast(0)

    /** Max height of the lower region: containerHeight - lockIconBounds.bottom. */
    fun lowerRegionMaxHeight(containerHeightPx: Int, lockIcon: Bounds): Int = (containerHeightPx - lockIcon.bottom).coerceAtLeast(0)
}
