package com.hui.tokens.keyguard

/**
 * How many notifications the lockscreen stack shows.
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 *  - `src/com/android/systemui/statusbar/notification/stack/NotificationStackSizeCalculator.kt`
 *    (`computeMaxKeyguardNotifications`, `computeHeightPerNotificationLimit`, `canStackFitInSpace`, `getSpaceNeeded`),
 *  - `packages/SystemUI/res/values/config.xml` (`keyguard_max_notification_count` = -1 → unlimited),
 *  - `packages/SystemUI/res/values/dimens.xml` (`notification_divider_height` 2dp, `notification_shelf_height` 48dp,
 *    `notification_section_divider_height`, `shelf_and_lock_icon_overlap` 48dp).
 * Modified for hatOS: the minimalism-setting "one important notification" policy and media handling are not modelled.
 */
object NotificationStackFit {
    const val DIVIDER_HEIGHT_DP = 2f      // notification_divider_height (max(1px, ...) in the source)
    const val SECTION_GAP_LOCKSCREEN_DP = 4f // notification_section_divider_height_lockscreen (StackScrollAlgorithm.getGapForLocation, onKeyguard)
    const val SHELF_ICON_CONTAINER_PADDING_DP = 13f // shelf_icon_container_padding (NotificationShelf.updateResources: mShelfIcons.setPadding(padding, 0, padding, 0))
    const val SHELF_HEIGHT_DP = 48f       // notification_shelf_height
    // NotificationIconContainer / StatusBarIconView @ frameworks/base 008444ab (packages/SystemUI/.../phone/NotificationIconContainer.java)
    const val SHELF_ICON_SLOT_SP = 22f      // android:dimen/status_bar_icon_size_sp (core/res dimens.xml); setIconSize(child.getWidth())
    const val SHELF_ICON_DRAWING_DP = 15f   // status_bar_icon_drawing_size (Google System UI 17 APK, see PORTING.md)
    const val OVERFLOW_DOT_RADIUS_SP = 2f   // overflow_dot_radius (mStaticDotDiameter = 2 * radius)
    const val OVERFLOW_DOT_PADDING_SP = 3f  // overflow_icon_dot_padding
    /**
     * `calculateIconXTranslations`: icons are laid left to right from the left bound; an icon overflows when `x + size * 2 > right` (not last child,
     * overflow dot enabled) or `x + size > right` (last child). Returns the number of icons drawn before the overflow dot; the dot replaces the
     * last child, so when [total] icons do not all fit, the dot is drawn after that many icons.
     */
    fun visibleIcons(total: Int, widthPx: Float, paddingPx: Float, iconSizePx: Float): Int {
        var x = paddingPx
        val right = widthPx - paddingPx
        for (i in 0 until total) {
            val last = i == total - 1
            val overflowing = if (last) x + iconSizePx > right else x + iconSizePx * 2f > right
            if (overflowing) return i
            x += iconSizePx
        }
        return total
    }
    const val MAX_KEYGUARD_NOTIFICATIONS = Int.MAX_VALUE // keyguard_max_notification_count = -1 → infiniteIfNegative

    /**
     * `calculateGapAndDividerHeight` for a row: divider 2dp always, plus the 4dp lockscreen section gap when the row begins a section and is not
     * first (`StackScrollAlgorithm.childNeedsGapHeight`, assuming rounded clusters are enabled — flag unverified).
     */
    fun gapDp(index: Int, beginsSection: Boolean): Float =
        DIVIDER_HEIGHT_DP + if (index > 0 && beginsSection) SECTION_GAP_LOCKSCREEN_DP else 0f

    private enum class Fit { FIT, FIT_IF_SAVE_SPACE, NO_FIT }
    private data class StackHeight(val notifs: Float, val notifsSaveSpace: Float, val shelfWithSpaceBefore: Float)

    /**
     * @param heights per-notification height when space allows (lockscreen: collapsed min height unless it can peek/is promoted)
     * @param heightsSavingSpace per-notification height when saving space (collapsed min height)
     * @param gaps gap + divider height added before each notification (index 0 included, as in `getSpaceNeeded`)
     */
    fun maxCount(
        heights: List<Float>, heightsSavingSpace: List<Float> = heights, gaps: List<Float>,
        notifSpace: Float, shelfSpace: Float, shelfHeight: Float, maxKeyguard: Int = MAX_KEYGUARD_NOTIFICATIONS,
    ): Int {
        if (notifSpace + shelfSpace <= 0f) return 0
        val seq = ArrayList<StackHeight>(heights.size + 1)
        seq += StackHeight(0f, 0f, shelfHeight)
        var n = 0f; var s = 0f
        for (i in heights.indices) {
            n += heights[i] + gaps[i]; s += heightsSavingSpace[i] + gaps[i]
            val shelfBefore = if (i == heights.lastIndex) 0f else gaps[i + 1] + shelfHeight
            seq += StackHeight(n, s, shelfBefore)
        }
        fun fit(h: StackHeight): Fit {
            if (h.shelfWithSpaceBefore == 0f) return when {
                h.notifs <= notifSpace -> Fit.FIT
                h.notifsSaveSpace <= notifSpace -> Fit.FIT_IF_SAVE_SPACE
                else -> Fit.NO_FIT
            }
            return when {
                h.notifs + h.shelfWithSpaceBefore <= notifSpace + shelfSpace -> Fit.FIT
                h.notifsSaveSpace + h.shelfWithSpaceBefore <= notifSpace + shelfSpace -> Fit.FIT_IF_SAVE_SPACE
                else -> Fit.NO_FIT
            }
        }
        // Sequence.lastIndexWhile: index of the last element before the first one failing the predicate (-1 if the first fails).
        fun lastIndexWhile(pred: (StackHeight) -> Boolean): Int {
            var last = -1
            for ((i, h) in seq.withIndex()) { if (pred(h)) last = i else break }
            return last
        }
        val withoutSaving = lastIndexWhile { fit(it) == Fit.FIT }
        val minCountAtHeightWithoutConstraints = 1 // 2 when media shows in the stack (not modelled)
        var max = if (withoutSaving == heights.size || withoutSaving >= minCountAtHeightWithoutConstraints) withoutSaving
                  else lastIndexWhile { fit(it) != Fit.NO_FIT }
        max = minOf(maxKeyguard, max)
        return maxOf(0, max)
    }
}
