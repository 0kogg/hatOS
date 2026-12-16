/*
 * Copyright (C) 2025 The Android Open Source Project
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
 *
 * Modified for hatOS: Compose token mirror of the pinned AOSP Android 17 QPR2
 * Settings/SettingsLib expressive resources. Every value below carries the
 * exact upstream resource it was read from.
 */
package com.hui.settings.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * SettingsLib expressive space tokens.
 *
 * Source: frameworks/base/packages/SettingsLib/SettingsTheme/res/values/dimens_expressive.xml
 * (`settingslib_expressive_space_*`), pinned at 008444ab4b0b846a884dcbe6de97d8d5cd4e7451.
 */
object SettingsSpace {
    val none = 0.dp
    val extraSmall1 = 2.dp
    val extraSmall2 = 4.dp
    val extraSmall3 = 6.dp
    val extraSmall4 = 8.dp
    val extraSmall5 = 10.dp
    val extraSmall6 = 12.dp
    val extraSmall7 = 14.dp
    val small1 = 16.dp
    val small2 = 18.dp
    val small3 = 20.dp
    val small4 = 24.dp
    val medium1 = 32.dp
    val medium2 = 36.dp
    val medium3 = 40.dp
    val medium4 = 48.dp
    val medium5 = 56.dp
    val large1 = 60.dp
    val large2 = 64.dp
    val large3 = 72.dp
    val large4 = 80.dp
    val large5 = 96.dp
}

/**
 * Corner radius tokens.
 *
 * Source: SettingsLib SettingsTheme res/values/dimens_expressive.xml
 * (`settingslib_expressive_radius_*`) and res/values-v36/dimens.xml
 * (`settingslib_preference_corner_radius` = 20dp).
 */
object SettingsCorner {
    val none = 0.dp
    val extraSmall1 = 2.dp
    val extraSmall2 = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val large1 = 16.dp
    val large2 = 20.dp
    val large3 = 24.dp
    val extraLarge1 = 28.dp
    val extraLarge2 = 32.dp
    val extraLarge3 = 42.dp
    val full = 360.dp

    /** `settingslib_preference_corner_radius`. */
    val preference = large2
}

/**
 * Preference / homepage / search layout dimensions.
 *
 * Sources:
 * - frameworks/base SettingsLib SettingsTheme res/layout-v36/settingslib_expressive_preference.xml
 * - .../layout/settingslib_expressive_preference_text_frame.xml
 * - .../layout-v36/settingslib_expressive_preference_icon_frame.xml
 * - .../layout/settingslib_expressive_preference_footer.xml
 * - packages/apps/Settings res/layout/homepage_preference_expressive.xml
 * - packages/apps/Settings res/layout/search_bar.xml + res/values/dimens.xml
 * - packages/apps/Settings res/layout/settings_homepage_container.xml
 * - SettingsLib CollapsingToolbarBaseActivity res/values-v31/dimens.xml,
 *   res/values-v36/styles_expressive.xml
 */
object SettingsDimens {
    // Preference row (settingslib_expressive_preference.xml / styles).
    val preferenceMinHeight = 72.dp
    // packages/apps/Settings res/values/dimens.xml `list_preferred_item_padding`
    // (root start/end padding of expressive preference rows).
    val listPreferredItemPadding = 16.dp
    val textFrameMinHeight = 40.dp
    val textFramePaddingVertical = 16.dp
    val textFramePaddingEnd = 16.dp
    val iconFrameSize = 40.dp // space_medium3
    val iconFrameMarginEnd = SettingsSpace.extraSmall6
    val iconSize = 40.dp
    val widgetFrameMinWidth = SettingsSpace.medium3
    val preferenceFooterPaddingBottom = SettingsSpace.extraSmall7
    val preferenceFooterPaddingStart = 52.dp

    // Group card: ripple padding 32dp, layer-list item inset 16dp
    // (settingslib_round_background.xml + SettingsPreferenceGroupAdapter).
    val groupContentPaddingHorizontal = 32.dp
    val groupCardMarginHorizontal = 16.dp

    // UntitledPreferenceCategory spacing between homepage groups.
    val groupSpacing = SettingsSpace.extraSmall6
    // Spacing between items inside one expressive group card (2dp, audit BUG-016).
    val groupItemSpacing = SettingsSpace.extraSmall1

    // Two-target divider (styles_preference_expressive.xml).
    val twoTargetDividerWidth = 1.dp
    val twoTargetDividerHeight = 40.dp
    val twoTargetDividerPaddingVertical = SettingsSpace.extraSmall7
    val twoTargetDividerPaddingEnd = SettingsSpace.extraSmall6

    // Homepage rows (homepage_preference_expressive.xml + res/values/dimens.xml).
    val homepagePreferenceMinHeight = 88.sp
    val homepageIconFramePaddingStart = 16.dp
    val homepageTextPaddingStart = 12.dp
    val homepageTextPaddingEnd = 16.dp
    val homepageTitleMarginHorizontal = 24.dp
    val homepageTitleMarginBottom = 8.dp

    // Search bar (search_bar.xml, SearchBarStyle_v2, res/values/dimens.xml).
    val searchBarMinHeight = 72.dp
    val searchBarCornerRadius = 40.dp
    val searchBarStrokeWidth = 1.dp
    val searchBarContainerTopPadding = SettingsSpace.extraSmall4
    val searchBarContainerBottomPadding = SettingsSpace.extraSmall4
    val searchBarHorizontalPadding = 16.dp
    val searchBarInnerPadding = 24.dp
    val searchBarTitleMarginStart = SettingsSpace.extraSmall4
    val searchBarTitlePaddingStart = (-4).dp
    val searchBarIconSize = 24.dp
    val searchBarTextSize = 20.sp
    val searchBarTitlePaddingEnd = 8.dp

    // Homepage content starts 8dp above the app bar (settings_homepage_container
    // marginTop=-8dp); the bar itself is searchBarContainerTopPadding + searchBarMinHeight +
    // searchBarContainerBottomPadding tall.
    val homepageContentTopOverlap = SettingsSpace.extraSmall4

    // Collapsing toolbar (CollapsingToolbarBaseActivity).
    val toolbarCollapsedHeight = 56.dp // ?android:attr/actionBarSize
    val toolbarExpandedHeight = 179.dp // settingslib_toolbar_layout_height
    val toolbarExpandedTitleMarginStart = 24.dp
    val toolbarExpandedTitleMarginEnd = 24.dp
    val toolbarExpandedTitleMarginBottom = SettingsSpace.medium1
    val toolbarCollapsedTitleInsetStart = 72.dp // actionbar_subsettings_contentInsetStart
    val toolbarBackIconSize = 24.dp
    val toolbarBackButtonSize = 48.dp
    val toolbarBackInsetStart = 16.dp
    val toolbarTitlePaddingEnd = 24.dp

    // MainSwitchBar (SettingsMainSwitchBar / MainSwitchBarPreference).
    val mainSwitchBarMinHeight = 72.dp
    val mainSwitchBarPaddingStart = 32.dp
    val mainSwitchBarPaddingEnd = 20.dp
    val mainSwitchBarPaddingVertical = 16.dp

    // M3 AlertDialog shape (extraLarge) used by SettingsLib dialogs.
    val dialogCornerRadius = 28.dp

    // List content bottom padding above the system navigation inset.
    val listBottomPadding = 24.dp
}

/**
 * Typography used by SettingsLib expressive preferences and the collapsing toolbar.
 *
 * Sources:
 * - SettingsLib SettingsTheme res/values/styles_expressive.xml
 *   (TextAppearance.SettingsLib.TitleMedium 16/24, TitleSmall 14/20,
 *    BodyMedium 14/20, PreferenceTitle, PreferenceSummary).
 * - CollapsingToolbarBaseActivity res/values-v36/styles_expressive.xml
 *   (expanded 36sp / collapsed 22sp).
 * - packages/apps/Settings res/values/styles.xml (TextAppearance.SearchBar 20sp).
 */
object SettingsType {
    val preferenceTitleSize = 16.sp
    val preferenceTitleLineHeight = 24.sp
    val preferenceSummarySize = 14.sp
    val preferenceSummaryLineHeight = 20.sp
    val categoryTitleSize = 14.sp
    val categoryTitleLineHeight = 20.sp
    val footerSize = 14.sp
    val footerLineHeight = 20.sp
    val searchSize: TextUnit = 20.sp
    val searchLineHeight: TextUnit = 28.sp
    val toolbarExpandedSize: TextUnit = 36.sp
    val toolbarExpandedLineHeight: TextUnit = 44.sp
    val toolbarCollapsedSize: TextUnit = 22.sp
    val toolbarCollapsedLineHeight: TextUnit = 28.sp
    val mainSwitchBarTitleSize: TextUnit = 16.sp
    val infoTitleSize: TextUnit = 16.sp
    val infoBodySize: TextUnit = 14.sp
}

/**
 * Homepage icon buckets and their `ic_homepage_*` colors.
 *
 * Source: packages/apps/Settings res/values/colors.xml and res/values-night/colors.xml
 * (`homepage_*_foreground` -> m3_ref_palette_*30, `homepage_*_background` ->
 * m3_ref_palette_*90 light / *80 night). Palette values are from the Material
 * Components `md.ref.palette` token set (Apache 2.0), which frameworks/base vendors
 * as m3_ref_palette_* in the Material library.
 */
object SettingsPalette {
    enum class Bucket { Network, ConnectedDevice, Apps, Notifications, Sound, Modes, HubMode, Display, Wallpaper, Storage, Battery, System, About, Safety, Security, Privacy, Location, Accounts, PersonalContext, Emergency, Accessibility, Support }

    private val blue30 = Color(0xFF04409F)
    private val blue80 = Color(0xFFA1C9FF)
    private val blue90 = Color(0xFFD0E4FF)
    private val blueVariant30 = Color(0xFF004D68)
    private val blueVariant80 = Color(0xFF67D4FF)
    private val blueVariant90 = Color(0xFFBDE9FF)
    private val pink30 = Color(0xFF8D0053)
    private val pink80 = Color(0xFFFFAEE4)
    private val pink90 = Color(0xFFFFD8EF)
    private val orange30 = Color(0xFF753403)
    private val orange80 = Color(0xFFFFB683)
    private val orange90 = Color(0xFFFFDCC3)
    private val yellow30 = Color(0xFF6D3A01)
    private val yellow80 = Color(0xFFFCBD00)
    private val yellow90 = Color(0xFFFFE07C)
    private val green30 = Color(0xFF00522C)
    private val green80 = Color(0xFF80DA88)
    private val green90 = Color(0xFFBEEFBB)
    private val grey30 = Color(0xFF474747)
    private val grey80 = Color(0xFFC7C7C7)
    private val grey90 = Color(0xFFE3E3E3)
    private val cyan30 = Color(0xFF004E5D)
    private val cyan80 = Color(0xFF60D5F3)
    private val cyan90 = Color(0xFFACEDFF)
    private val red30 = Color(0xFF8A1A16)
    private val red80 = Color(0xFFFFB3AE)
    private val red90 = Color(0xFFFFDADC)
    private val purple30 = Color(0xFF5629A4)
    private val purple80 = Color(0xFFD9BAFD)
    private val purple90 = Color(0xFFEEDCFE)

    fun foreground(bucket: Bucket): Color = when (bucket) {
        Bucket.Network, Bucket.ConnectedDevice -> blueVariant30
        Bucket.Apps -> blue30
        Bucket.Notifications, Bucket.Sound, Bucket.Modes -> pink30
        Bucket.HubMode, Bucket.Display, Bucket.Wallpaper -> orange30
        Bucket.Storage -> yellow30
        Bucket.Battery -> green30
        Bucket.System, Bucket.About -> grey30
        Bucket.Safety, Bucket.Emergency -> red30
        Bucket.Security, Bucket.Privacy, Bucket.Location, Bucket.Accounts,
        Bucket.PersonalContext -> cyan30
        Bucket.Accessibility, Bucket.Support -> purple30
    }

    fun background(bucket: Bucket, dark: Boolean): Color = when (bucket) {
        Bucket.Network, Bucket.ConnectedDevice -> if (dark) blueVariant80 else blueVariant90
        Bucket.Apps -> if (dark) blue80 else blue90
        Bucket.Notifications, Bucket.Sound, Bucket.Modes -> if (dark) pink80 else pink90
        Bucket.HubMode, Bucket.Display, Bucket.Wallpaper -> if (dark) orange80 else orange90
        Bucket.Storage -> if (dark) yellow80 else yellow90
        Bucket.Battery -> if (dark) green80 else green90
        Bucket.System, Bucket.About -> if (dark) grey80 else grey90
        Bucket.Safety, Bucket.Emergency -> if (dark) red80 else red90
        Bucket.Security, Bucket.Privacy, Bucket.Location, Bucket.Accounts,
        Bucket.PersonalContext -> if (dark) cyan80 else cyan90
        Bucket.Accessibility, Bucket.Support -> if (dark) purple80 else purple90
    }
}

/** Lists the concrete values above so call sites can stay declarative. */
object SettingsTokens {
    val listBottomPadding: Dp = SettingsDimens.listBottomPadding
}
