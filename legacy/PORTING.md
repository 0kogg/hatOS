# HUI OS Porting Provenance

This document records the exact upstream AOSP source files and unpacked BigKaka AGC APK resources used to port `hui-os` components.

## A. SystemUI (`com.android.systemui`)
- **Brightness Slider (`PlatformSlider`)** -> `QuickSettingsShade.kt` (`AospPlatformBrightnessSlider`)
  - Upstream: AOSP `PlatformSlider.kt` (`sliderHeight = 64.dp`, `DefaultPlatformSliderDraggingCornerRadius = 8.dp`, idle `32.dp` capsule, `secondaryContainer` track, `primary` indicator, live numeric percentage while dragging, `4.dp` trailing end dot).
- **Quick Settings Tiles (`InfiniteGrid` / `CommonTile`)** -> `QuickSettingsShade.kt` (`AospInfiniteTile`)
  - Upstream: AOSP `InfiniteTile.kt`, `CommonTile.kt` (`TileHeight = 72.dp`, `ToggleTargetSize = 56.dp`, `LargeTileIconSize = 28.dp`, `TilePadding = 8.dp`, `TileArrangementPadding = 6.dp`, `InactiveCornerRadius = 50.dp`, `ActiveTileCornerRadius = 24.dp`, `ActiveIconCornerRadius = 16.dp`; dual-target `surfaceVariant` card + `primary` icon box vs single-target `primary` fill; tap bounce spring).
- **QS Pager & Footer & Edit Mode** -> `QuickSettingsShade.kt` (`AospPagerDots`, `QsEditModeContent`)
  - Upstream: AOSP `PaginatedGridLayout.kt`, `PagerDots.kt` (`6.dp` dots, `4.dp` gap, morphing active capsule), `EditMode.kt`, `EditTile.kt` (`CurrentTilesGrid` bordered outline with reorder & remove controls + `AvailableTileGrid`), `FooterActions.kt` (`40.dp` `CircleShape` action buttons).
- **Status Bar Icons** -> `StatusBar.kt`
  - Upstream: AOSP `SignalDrawable.java` (`VIEWPORT = 24f`, `PAD = 2f/24f`, `DOT_SIZE = 3f/24f` cut-out indicator on no-service), `BatteryLayersDrawable` + `BatteryFillDrawable` + `battery_unified_frame` + `BatteryPercentText.kt` (`24x14` unified frame), `ThemedBatteryDrawable.kt` (classic upright icon).
- **Notifications & Heads-Up Banner** -> `QuickSettingsShade.kt` & `HuiPhoneRoot.kt`
  - Upstream: AOSP `notification_template_material_base.xml`, `sysui_dimens` (`notification_corner_radius = 28.dp`, `notification_corner_radius_small = 4.dp`), `NotificationsShadeOverlay.kt`, inline reply input & dismissible top Heads-Up Notification banner.

## B. Settings (`com.android.settings` / `SettingsLib` Spa)
- **Settings Spa Dimensions, Shapes & MainSwitch** -> `SettingsApp.kt`
  - Upstream: AOSP `SpaSettingsDimension.kt` (`preferenceMinHeight = 72.dp`, `itemIconContainerSizeSmall = 40.dp`), `SpaSettingsShape.kt`, `SpaSettingsScaffold.kt`, `SpaMainSwitchPreference.kt` (`CircleShape`, `primaryContainer` / `secondaryContainer`, `32.dp` start / `20.dp` end padding), `settings_search_bar.xml` (`52.dp` height, `28.dp` radius), `top_level_settings_v2.txt`, `network_provider_internet.xml`, `my_device_info.xml` (tap-to-copy device identifiers via clipboard), `development_settings.xml` (working Animator Duration Scale `0x`–`2x` wired to `LocalHuiAnimScale`).

## C. Launcher3 & Keyguard (`com.android.launcher3` / SystemUI Keyguard)
- **Keyguard Clock & Bottom Affordances** -> `LockAndLauncher.kt` (`HuiLockScreen`)
  - Upstream: AOSP `DefaultClockSection.kt` (responsive large vs compact clock), `BottomAreaSection.kt` (`keyguard_affordance_fixed_width/height = 48.dp` bottom-left Flashlight & bottom-right Camera shortcuts + `64.dp` UDPS fingerprint).
- **Workspace Grid, Search Pill & All Apps** -> `LockAndLauncher.kt` (`HuiLauncherHome`, `HuiAppDrawer`) + `HuiAppIcons.kt`
  - Upstream: AOSP `launcher_profiles.xml` (`4x5` workspace grid), Smartspace (`At a Glance`), `all_apps_search.xml` (`search_container_all_apps`, `52.dp`), Suggested apps row + A–Z index fast-scroller rail, long-press app shortcuts popup, bespoke adaptive Canvas vectors (`HuiAppIcons.kt`).

## D. Apps & Unpacked BigKaka AGC 9.6.19 APK
- **Pixel Camera Mod (BigKaka AGC)** -> `EasterEggAndGcam.kt` (`PixelCameraApp`)
  - Upstream APK: `AGC9.6.19_V7.0.apk` unpacked via `apktool_3.0.3` + `AmiX.agc` (`agc_btn_leica.xml`, `agc_lut_dialog.xml`, `agc_focal_control.xml`, `agc_activity_custom_watermark.xml`, `agc_config_load_dialog.xml`, `agc_exposure.xml`; keys `lib_profile_title_key`, `lib_lut_key`, `pref_watermark_type_key`, `pref_awb_key`, `pref_manual_focus_far_key`).
- **ExactCalculator, DeskClock, Dialer, Messages, Files** -> `UtilityAndSystemApps.kt` & `DialerAndMessagesApps.kt`
  - Upstream: AOSP `ExactCalculator` (toggleable Scientific Drawer: `DEG`/`RAD`, `sin`, `cos`, `tan`, `ln`, `log`, `π`, `e`, `^`, `√`, `x²`, `1/x`), `deskclock_activity.xml`, `dialpad_xml.txt`, `messaging_colors.txt`, `DocumentsUI` (`FilesApp`), plus `PhotosApp`, `RecorderApp`, `NotesApp`, and `BrowserApp`.
- **Android 16 Space Easter Egg** -> `EasterEggAndGcam.kt` (`AndroidEasterEggScreen`)
  - Upstream: AOSP `PlatLogoActivity` hold-to-ignite orb + interactive orbital spacecraft physics.

## E. Continuous Gesture Physics
- **Gesture Input & Viewport Transitions** -> `HuiPhoneRoot.kt` (`NormalOsViewport`) & `LockAndLauncher.kt` (`AndroidNavBar`)
  - Implements `PointerEventPass.Initial` live finger-tracking for `shadeDragProgress` (`0f..1f`), `homeGestureProgress` (live scale/corner rounding & vertical lift into Home/Recents), predictive `edgeBackProgress`, continuous Lockscreen unlock drag, and horizontal gesture-pill recent-app scrubbing.
