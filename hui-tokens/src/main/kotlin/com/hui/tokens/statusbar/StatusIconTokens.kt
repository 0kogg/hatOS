package com.hui.tokens.statusbar

/**
 * Status bar icon vectors.
 * Source: `platform/frameworks/base` @ 008444ab4b0b846a884dcbe6de97d8d5cd4e7451.
 */
object StatusIconTokens {
    /** `SystemUI/res/drawable/stat_sys_airplane_mode.xml`: 18 x 16dp, viewport 18 x 16, clipped to `M0.31,0h16v16h-16z`. */
    object Airplane {
        const val WIDTH_DP = 18f
        const val HEIGHT_DP = 16f
        const val VIEWPORT_WIDTH = 18f
        const val VIEWPORT_HEIGHT = 16f
        const val CLIP_LEFT = 0.31f
        const val CLIP_RIGHT = 16.31f
        const val PATH = "M14.87,9.21L9.56,5.67V2.32C9.56,1.67 9.09,1.07 8.44,1.01C7.69,0.94 7.06,1.52 7.06,2.25V5.67L1.75,9.21C1.48,9.39 1.31,9.7 1.31,10.03C1.31,10.73 2.02,11.21 2.67,10.94L7.06,9.11V11.93L5.16,13.26C4.94,13.41 4.81,13.66 4.81,13.93C4.81,14.47 5.33,14.86 5.85,14.71L8.31,14.01L10.77,14.71C11.29,14.86 11.81,14.47 11.81,13.93C11.81,13.66 11.68,13.42 11.46,13.26L9.56,11.93V9.11L13.95,10.94C14.6,11.21 15.31,10.73 15.31,10.03C15.31,9.7 15.15,9.39 14.87,9.21Z"
    }

    /** `SystemUI/res/drawable/stat_sys_dnd.xml`: inset 2.5dp left/right around `core/res/.../ic_qs_dnd.xml` (17 x 17dp, viewport 24 x 24). */
    object Dnd {
        const val ICON_SIZE_DP = 17f
        const val INSET_HORIZONTAL_DP = 2.5f
        const val VIEWPORT = 24f
        const val PATH = "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8zM7,11h10v2L7,13z"
    }
}
