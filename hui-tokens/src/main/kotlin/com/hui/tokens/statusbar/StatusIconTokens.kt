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

    /**
     * `SystemUI/.../statusbar/ScreenRecordDrawable.java` (level 0, no countdown): `ic_screen_record_background` pill
     * (`screenrecord_status_color`, radius `screenrecord_status_icon_bg_radius`) with `ic_screenrecord` drawn in a
     * `2 * screenrecord_status_icon_radius` square; `getPadding` adds `status_bar_horizontal_padding` on both sides.
     * Dimens: `res/values/dimens.xml`; colour: `res/values/colors.xml`.
     */
    object ScreenRecord {
        const val WIDTH_DP = 21f              // screenrecord_status_icon_width
        const val HEIGHT_DP = 17.5f           // screenrecord_status_icon_height
        const val BACKGROUND_RADIUS_DP = 8f   // screenrecord_status_icon_bg_radius
        const val ICON_RADIUS_DP = 7f         // screenrecord_status_icon_radius
        const val HORIZONTAL_PADDING_SP = 2.5f // status_bar_horizontal_padding
        const val COLOR = 0xFFE94235L         // screenrecord_status_color
        const val VIEWPORT = 960f             // ic_screenrecord.xml viewport (24dp vector)
        const val ICON_PATH = "M480,680Q397,680 338.5,621.5Q280,563 280,480Q280,397 338.5,338.5Q397,280 480,280Q563,280 621.5,338.5Q680,397 680,480Q680,563 621.5,621.5Q563,680 480,680ZM800,480Q800,438 790,399Q780,360 761,325Q753,310 754.5,293Q756,276 770,266Q784,256 801,260Q818,264 826,278Q852,323 866,373.5Q880,424 880,480Q880,536 865.5,587Q851,638 825,683Q817,697 800.5,700.5Q784,704 770,694Q756,684 754,667Q752,650 760,635Q779,600 789.5,561.5Q800,523 800,480ZM480,160Q437,160 398.5,170.5Q360,181 325,200Q310,208 293,206Q276,204 266,190Q256,176 259.5,159.5Q263,143 277,135Q322,109 373,94.5Q424,80 480,80Q536,80 587,94.5Q638,109 683,135Q698,143 701.5,159.5Q705,176 695,190Q685,204 668,206Q651,208 636,200Q601,181 562,170.5Q523,160 480,160ZM160,480Q160,523 170.5,561.5Q181,600 200,635Q208,650 206,667Q204,684 190,694Q176,704 159.5,700.5Q143,697 135,683Q109,638 94.5,587Q80,536 80,480Q80,424 94,373.5Q108,323 134,278Q142,264 159,260Q176,256 190,266Q204,276 205.5,293Q207,310 199,325Q180,360 170,399Q160,438 160,480ZM480,800Q522,800 561,790Q600,780 635,761Q650,753 666.5,755Q683,757 693,771Q703,785 699.5,801.5Q696,818 682,826Q637,852 586.5,866Q536,880 480,880Q424,880 373.5,866Q323,852 278,826Q264,818 260,801Q256,784 266,770Q276,756 293,754.5Q310,753 325,761Q360,780 399,790Q438,800 480,800Z"
    }
}
