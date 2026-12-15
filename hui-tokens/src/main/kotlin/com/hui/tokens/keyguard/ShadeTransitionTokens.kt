package com.hui.tokens.keyguard

import androidx.compose.animation.core.Easing
import com.hui.tokens.motion.AospInterpolators

/**
 * Per-element fades of the shade open transition on phones (`!isLargeScreenPortrait`).
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451,
 * `packages/SystemUI/compose/features/src/com/android/systemui/scene/ui/composable/transitions/ToSingleShadeTransition.kt`:
 * `spec = tween(500)`; `fractionRange(end = .5f)` fades the shade header elements; `fractionRange(start = .58f)` fades
 * `QuickSettings.Elements.FooterActions`; `fractionRange(start = .42f, easing = Easings.Legacy)` fades
 * `Notifications.Elements.StackPlaceholder` and `EmptyShadeContent`; `fade(Shade.Elements.BackgroundScrim)` over the full range.
 */
object ShadeTransitionTokens {
    const val DURATION_MS = 500
    const val HEADER_FADE_END = 0.5f
    const val FOOTER_FADE_START = 0.58f
    const val STACK_FADE_START = 0.42f
    val stackFadeEasing: Easing = AospInterpolators.Legacy

    private fun range(progress: Float, start: Float, end: Float, easing: Easing? = null): Float {
        val f = ((progress - start) / (end - start)).coerceIn(0f, 1f)
        return easing?.transform(f) ?: f
    }
    fun headerAlpha(progress: Float) = range(progress, 0f, HEADER_FADE_END)
    fun footerAlpha(progress: Float) = range(progress, FOOTER_FADE_START, 1f)
    fun stackAlpha(progress: Float) = range(progress, STACK_FADE_START, 1f, stackFadeEasing)
}
