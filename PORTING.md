# hatOS Porting Provenance Ledger

## Target Build & Reference Device Identity
- **Target OS**: Android 17 QPR2 (SDK `37.2`, `26Q4`)
- **AOSP Branch**: `android17-qpr2-release`
- **Build ID**: `CP4A.261205.010` (from `platform/build/core/build_id.mk` on `android17-qpr2-release`)
- **Primary Reference Device**: Google Pixel 10 (`1080 x 2424` px, ~`422 ppi` / `420dpi` class = `2.625f` density -> `411.4 x 923.4 dp`, 60–120 Hz OLED, fontScale `1.0`, en-US)
- **Legacy Baseline Preserved At**: git branch & tag `legacy-v1` (moved to `legacy/` during rebuild)

## Ported Sources

### Section A — Tokens, Theming, Typography, Blur, Sounds, Haptics
- **HCT / TonalPalette / DynamicScheme / QuantizerCelebi / Score**
  - Source: `platform/external/material-color-utilities` (`java/{blend, contrast, dislike, dynamiccolor, hct, palettes, quantize, scheme, score, temperature, utils}`) & `platform/frameworks/libs/systemui/monet/src/com/android/systemui/monet/{ColorScheme.java, Shades.java}` (`android17-qpr2-release`)
  - Target: `:hui-tokens` (`com.google.ux.material.libmonet.*` / `com.hui.tokens.color.HuiDynamicColorEngine`)
- **AOSP Interpolators & Motion Tokens**
  - Source: `frameworks/base/core/res/res/interpolator/{emphasized.xml, emphasized_accelerate.xml, emphasized_decelerate.xml, standard.xml, standard_accelerate.xml, standard_decelerate.xml, fast_out_slow_in.xml, fast_out_extra_slow_in.xml, aggressive_ease.xml}` (`android17-qpr2-release`)
  - Target: `:hui-tokens` (`com.hui.tokens.motion.AospInterpolators`)
- **AOSP SystemUI Platform Theme & Typography Tokens**
  - Source: `frameworks/base/packages/SystemUI/compose/core/src/com/android/compose/theme/{PlatformTheme.kt, AndroidColorScheme.kt}` and `typography/{TypeScaleTokens.kt, TypefaceTokens.kt, TypographyTokens.kt, VariableFontTypeScaleEmphasizedTokens.kt, PlatformTypography.kt}` (`android17-qpr2-release`)
  - Fonts: Google Fonts SIL OFL 1.1 `GoogleSans[GRAD,opsz,wght].ttf`, `GoogleSansFlex[ROND,opsz,slnt,wdth,wght].ttf`, `Roboto[wdth,wght].ttf`, `RobotoFlex.ttf`, `MaterialSymbolsRounded.ttf` (`hui-tokens/src/main/resources/fonts/`)
  - Target: `:hui-tokens` (`com.hui.tokens.type.*`, `com.hui.tokens.color.AndroidColorSchemeTokens`)
- **AOSP Blur & Window Parameters**
  - Source: `frameworks/base/packages/SystemUI/compose/features/src/com/android/systemui/blur/ui/composable/ComposeBlurUtils.kt`, `BlurUtils.kt`, `BlurConfig.kt`, `packages/SystemUI/res/values/dimens.xml` (`max_shade_window_blur_radius = 34dp`, `max_window_blur_radius = 23px`, `min_window_blur_radius = 1px`) (`android17-qpr2-release`)
  - Target: `:hui-tokens` (`com.hui.tokens.effects.BlurTokens`)
- **Quick Settings & Shade Dimensions / Config**
  - Source: `frameworks/base/packages/SystemUI/res/values/shade_dimens.xml`, `shade_config.xml` (`config_dualShadeEnabledByDefault = true`, `config_invocationGestureSplitRatio = 0.75f`) (`android17-qpr2-release`)
  - Target: `:hui-tokens` (`com.hui.tokens.dimen.ShadeDimens`, `SystemDimens`)
- **Haptics & Audio Constants**
  - Source: `frameworks/base/core/java/android/os/VibrationEffect.java`, `android/view/HapticFeedbackConstants.java`, `frameworks/base/data/sounds/effects/{,material/ogg}` (`android17-qpr2-release`)
  - Target: `:hui-tokens` (`com.hui.tokens.feedback.SoundHapticTokens`) & `scripts/fetch-proprietary-assets.ps1`

### Section A2 — Material 3 Expressive (`008444ab4b0b846a884dcbe6de97d8d5cd4e7451` / Compose M3 `1.13.0`)
- **Expressive Motion & Bounce / Squish**
  - Source: `androidx.compose.material3.tokens.ExpressiveMotionTokens` (`0.8f/380f`, `0.6f/800f`, `0.8f/200f`, `1.0f/1600f`, `1.0f/3800f`, `1.0f/800f`), `packages/SystemUI/compose/core/src/com/android/compose/theme/PlatformTheme.kt`, `com/android/compose/animation/{Easings.kt, Bounceable.kt}`, `packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/infinitegrid/SquishTile.kt`
  - Target: `:hui-tokens` (`HuiMotionTokens`, `HuiScaledExpressiveMotionScheme`, `AospInterpolators.PredictiveBack`, `verticalSquish`) & `HuiPlatformTheme`
- **Expressive Shapes, Spa Dimensions & Tile States**
  - Source: `androidx.compose.material3.tokens.ShapeTokens`, `packages/SettingsLib/Spa/spa/src/com/android/settingslib/spa/framework/theme/{SettingsShape.kt, SettingsRadius.kt, SettingsSpace.kt, SettingsDimension.kt, SettingsTheme.kt}`, `packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/infinitegrid/{CommonTile.kt, Tile.kt}`
  - Target: `:hui-tokens` (`HuiShapes`, `SpaSettingsShapes`, `SpaSettingsDimens`, `CommonTileDimens`, `animateExpressiveCornerShapeAsState`, `HuiExpressiveComponents`), `:hui-systemui` (`QuickSettingTile`, `BrightnessControl`), `:hui-settings` (`SettingsScreen`)
- **Shade Panel Translucent Surfaces & Blur Fallbacks**
  - Source: `packages/SystemUI/src/com/android/systemui/shade/ui/ShadeColors.kt`, `statusbar/BlurUtils.kt`, `keyguard/ui/transitions/BlurConfig.kt`, `core/res/res/values/colors.xml`, `core/res/res/color/shade_panel_*`
  - Target: `:hui-tokens` (`AndroidColorSchemeTokens.shadePanelTranslucent` / `shadePanelFallback`, `BlurTokens.blurRadiusOfRatio`, `Modifier.aospSurfaceBlur`), `:hui-systemui` (`Shade`), `:hui-os` (`HuiPhoneRoot`)

### Section B — Launcher (`91b64952f67240db038e90bfeed2c7e297697d9c`)
- **B1.1 Grid & `DeviceProfile` Math**:
  - Source: `packages/apps/Launcher3` (`InvariantDeviceProfile.java`, `DeviceProfile.kt`, `deviceprofile/{DeviceProfileBuilder.kt, WorkspaceProfile.kt, HotseatProfile.kt, HotseatProfileInitialValues.kt, AllAppsProfile.kt, FolderProfile.kt}`, `responsive/{SizeSpec.kt, ResponsiveSpec.kt, ResponsiveCellSpecsProvider.kt}`, `util/{CellContentDimensions.kt, IconSizeSteps.kt}`, `Utilities.java`, `res/xml/{device_profiles.xml, spec_fallback_*.xml}`, `res/values/config.xml`) (`android17-qpr2-release`).
  - Target: `:hui-launcher` (`com.hui.launcher.profile.{LauncherProfile, CellContentDimensions, IconSizeSteps, SizeSpec, AxisSpec, HotseatProfileMetrics, AllAppsProfileMetrics, FolderProfileMetrics}`). Implements `insetPadding`, `calculateCellWidth`/`calculateCellHeight`, `widgetPadding`, `AllApps` & `Folder` `CellContentDimensions` reduction, `Hotseat` `borderSpace`/`qsbWidth`/`qsbVisualHeight` (`63dp - 2*6dp`), and landscape `isVerticalBarLayout` + `isSeascape`.
- **B2.1–B2.10 Home Screen Workspace, Icons, Popups, Folders & Edit Mode**:
  - Source: `packages/apps/Launcher3` (`PageIndicatorDots.java`, `WallpaperOffsetInterpolator.java`, `ClippedFolderIconLayoutRule.java`, `FolderAnimationManager.java`, `PopupContainerWithArrow.kt`, `ArrowPopup.java`, `SpringLoadedState.java`, `EditModeState.kt`, `AllAppsState.java`, `OverviewState.java`, `BaseDepthControllerImpl.java`, `BottomSheetProfile.kt`, `res/values/{dimens.xml, colors.xml, styles.xml}`, `quickstep/res/values/config.xml`), `frameworks/base/core/res/res/values/config.xml` (`config_wallpaperMaxScale = 1.10`), and `frameworks/libs/systemui/iconloaderlib/src/com/android/launcher3/icons/{ShadowGenerator.java, DotRenderer.java}` (`0299634ef3abacd2110085a93bbd5ae8752c3950`).
  - Target: `:hui-launcher` (`com.hui.launcher.tokens.LauncherWorkspaceTokens`, `com.hui.launcher.ui.{LauncherWorkspaceComponents, LauncherScreen}`, `com.hui.launcher.LauncherState`). Implements continuous wallpaper parallax/depth zoom & `30dp` depth blur, `PageIndicatorDots` (`6dp` dots, `4dp` gap, `128/255` alpha, liquid pill stretch), `ShadowGenerator` & `DotRenderer` (`0.228f`), `PopupContainerWithArrow` (`216dp`, `12x10dp` directional arrow, tiered shades, deep & system shortcuts), `ClippedFolderIconLayoutRule` circular folder icon preview & `OpenFolderPopup` (`34dp` backdrop blur, `#EFEDED`/`#1F2020`, `200ms` standard expand), and `SpringLoadedState` edit mode with cross-page drag/reorder.
- **B2.11–B3.3 Widgets Bottom Sheet, Resize Frame & All Apps Drawer**:
  - Source: `packages/apps/Launcher3` (`RecyclerViewFastScroller.java`, `WorkProfileManager.java`, `res/layout/{all_apps.xml, all_apps_bottom_sheet_background.xml, all_apps_personal_work_tabs.xml, all_apps_fast_scroller.xml, all_apps_empty_search.xml, floating_search_bar.xml, private_space_header.xml, search_container_all_apps.xml, app_widget_resize_frame_compose.xml, widget_picker_activity.xml}`, `res/values/{dimens.xml, styles.xml}`) (`91b64952f67240db038e90bfeed2c7e297697d9c`).
  - Target: `:hui-launcher` (`WidgetPickerTokens`, `AllAppsTokens`, `LauncherWidgets.kt`, `LauncherAllApps.kt`, `LauncherScreen.kt`). Implements rounded widget picker bottom sheet with expandable sections & resize frame, All Apps sheet handle, `48dp` sticky search bar, Personal/Work segmented pill tabs + pause toggle, predicted row divider, `72dp` Private Space header card, `75x62dp` fast-scroll bubble, `20dp`/`4dp` grouped search result cards, and `600ms`/`300ms` drawer open/close transitions.
- **B4–B6 Quickstep Overview, Split Screen, App Bubbles, Launch Transitions & Wallpaper/Home Settings**:
  - Source: `packages/apps/Launcher3` (`quickstep/res/values/dimens.xml`, `quickstep/res/layout/{overview_actions_container.xml, overview_clear_all_button.xml, overview_empty_recents_message.xml, task_header_view.xml, task.xml, task_menu.xml, split_instructions_view.xml, bubblebar_item_view.xml}`, `quickstep/src/com/android/quickstep/views/OverviewActionsView.java`, `quickstep/src/com/android/launcher3/QuickstepTransitionManager.java`) (`91b64952f67240db038e90bfeed2c7e297697d9c`).
  - Target: `:hui-launcher` (`OverviewTokens`, `BubbleTokens`, `QuickstepMotionTokens`, `LauncherScreen.kt`, `TaskWindows.kt`, `LauncherState.kt`) & `:hui-os` (`HuiPhoneRoot.kt`). Implements AOSP Overview card/actions spacing, `0.73f/800f` dismiss spring, `12dp` rounded split panes, Android 17 floating Bubble Bar + expandable live app bubble window, `500ms`/`266ms` Quickstep launch/return transitions, Spa Home Settings + Home/Lock preview & Material You tonal style swatches.
  - Pinned manifest: 75 immutable AOSP files verified by `scripts/verify-aosp-reference.ps1` via `reference/aosp/SOURCES.json`.
  - Note: `Sections C–G` below remain in progress against full source/APK parity until each sub-item is verified against pinned AOSP / Pixel APKs.
- **C.1 Keyguard clock (Flex clock, QPR2 default)**:
  - Source: `frameworks/base` @ `008444ab4b0b846a884dcbe6de97d8d5cd4e7451`, `packages/SystemUI/customization/src/com/android/systemui/shared/clocks/{DefaultClockProvider.kt, controller/FlexClockController.kt, controller/FlexClockFaceController.kt, controller/FlexClockViewGroupController.kt, view/FlexClockTextView.kt, view/FlexClockViewGroup.kt}`, `packages/SystemUI/customization/clocks/common/src/com/android/systemui/customization/clocks/{TextStyle.kt, view/DigitalClockTextView.kt}`, `packages/SystemUI/customization/clocks/common/res/values/dimens.xml`.
  - Target: `:hui-tokens` `com.hui.tokens.keyguard.KeyguardClockTokens` (test: `TokensVerificationTest.keyguardClockTokensMatchPinnedFlexClockSource`), used by `LockScreen` in `:hui-systemui` `SystemUiScreen.kt`.
  - Not yet fetched (Gitiles returned 429): `plugin/.../ClockFontAxis.kt`, `AnimationState.kt`; `GSFAxes` tag names (`wght`/`wdth`/`ROND`/`slnt`) are taken from the font, not yet from source.
- **C.2 Keyguard layout dimens**: source `frameworks/base` @ `008444ab4b0b846a884dcbe6de97d8d5cd4e7451` `packages/SystemUI/res/values/dimens.xml`; target `:hui-tokens` `KeyguardLayoutTokens` (test `keyguardLayoutTokensMatchPinnedSystemUiDimens`), partly used by `LockScreen` in `:hui-systemui`.
- **C.1 Large clock digit layout**: source `.../shared/clocks/view/FlexClockViewGroup.kt` (`calculateSize`, `getChildFrame`, step delays) and `DigitalClockTextView.kt` (ink-bounds measurement) @ `008444ab...`; target `KeyguardClockLayout` (:hui-tokens, test `flexClockLayoutMatchesViewGroupMath`) and `KeyguardFlexClock.kt` (:hui-systemui).
- **C.2 Lockscreen scene**: source `frameworks/base` @ `008444ab...` `packages/SystemUI/compose/features/src/com/android/systemui/keyguard/ui/composable/elements/{LockscreenRootElementProvider, LockscreenUpperRegionElementProvider, LockscreenLowerRegionElementProvider, ClockRegionElementProvider, LockIconElementProvider, IndicationAreaElementProvider, SmartspaceElementProvider}.kt`; target `KeyguardSceneLayout` (:hui-tokens, test `keyguardSceneLayoutMatchesLockscreenSceneLayout`) and `LockScreen` in `:hui-systemui`.
- **C.3 PIN pad**: source `frameworks/base` @ `008444ab...` `packages/SystemUI/compose/features/src/com/android/systemui/bouncer/ui/composable/{PinBouncer.kt, BouncerContent.kt}`, `packages/SystemUI/src/com/android/systemui/bouncer/shared/constants/KeyguardBouncerConstants.kt`, `.../bouncer/ui/BouncerColors.kt`; target `BouncerPinTokens` (:hui-tokens, test `bouncerPinTokensMatchPinBouncerSource`) and `KeyguardBouncerPin.kt` (:hui-systemui).
- **C.3 Pattern bouncer**: source `frameworks/base` @ `008444ab...` `packages/SystemUI/compose/features/src/com/android/systemui/bouncer/ui/composable/PatternBouncer.kt`, `packages/SystemUI/res/values/dimens.xml` (`biometric_auth_pattern_view_size`); target `BouncerPatternTokens` (:hui-tokens, test `bouncerPatternTokensMatchPatternBouncerSource`) and `PatternGrid` in `:hui-systemui` `SystemUiScreen.kt`.
- **C.3 Pattern behaviour**: source `.../bouncer/ui/viewmodel/{PatternBouncerViewModel, AuthMethodBouncerViewModel}.kt` and `frameworks/base/core/res/res/values/dimens.xml` (`lock_pattern_dot_hit_factor`) @ `008444ab...`; target `BouncerPatternTokens.hitDot` (test `patternHitTestMatchesViewModel`) and the gesture in `PatternGrid`.

### C.3 PIN input shapes (2026-12-15)
- `hui-tokens/.../keyguard/BouncerPinShapes.kt` ← `packages/SystemUI/res/drawable/bouncer_shape_{1..6}.xml` @ frameworks/base 008444ab (path data, 67/33/283ms timeline, interpolators) and `res-keyguard/values/dimens.xml` `password_shape_size` 30dp; sequencing from `PinInputDisplay.kt` (`ShapeAnimations`). Modified for hatOS (Compose-drawn paths). Capture: `C03b_pin_entered`.
- C.3 password field: `PasswordBouncer.kt` @ frameworks/base 008444ab (`OutlinedSecureTextField` shape 28dp, `surfaceEffect1`, `secondary` focus border, `keyguard_password_field_width` 276dp). Capture: `C05b_password_bouncer`.
