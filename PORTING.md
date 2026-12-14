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

### Section B — Launcher phone fallback foundation (partial)
- Source recorded by the previous session: `platform/packages/apps/Launcher3` on `android17-qpr2-release`.
- Preserved XMLs: `res/xml/device_profiles.xml` and `spec_fallback_{workspace,workspace_cell,hotseat,all_apps,all_apps_cell,folder}.xml`, copied from `scratch/aosp17qpr2/launcher/` to `hui-launcher/src/main/resources/launcher3/` with upstream copyright/license headers intact.
- Algorithms consulted from that cache: `responsive/SizeSpec.kt`, `responsive/ResponsiveSpec.kt` (`CalculatedResponsiveSpec`), `deviceprofile/parser/DisplayOption.kt`, `deviceprofile/HotseatProfileInitialValues.kt`, `WorkspaceProfile.kt`, `AllAppsProfile.kt`, `FolderProfile.kt`, `DeviceProfileBuilder.kt`, and `Utilities.java`.
- Targets: `com.hui.launcher.profile.{SizeSpec,AxisSpec,LauncherProfile,LauncherResources}`. Portrait phone fallback calculations are implemented. Direct font-metric fitting and landscape layout are desktop adaptations, documented in `FIDELITY.md`.
- Upstream access was subsequently restored. All seven XML snapshots matched the pinned Launcher3 revision below. The manifest at `reference/aosp/SOURCES.json` records 15 immutable source/resource URLs and SHA-256 hashes; `scripts/verify-aosp-reference.ps1` verifies or re-fetches them.
- `LauncherState`, preferences, Compose workspace/drawer/overlays/recents/settings and vector wallpaper are local implementations, not copied Pixel Launcher UI. Material Symbols come from the already bundled licensed font. No proprietary app or wallpaper assets were added.

### Pinned revisions and additional ports — 2026-12-14
- Launcher3: `91b64952f67240db038e90bfeed2c7e297697d9c` on `android17-qpr2-release`.
- Frameworks/base: `008444ab4b0b846a884dcbe6de97d8d5cd4e7451` on the same branch.
- Frameworks/libs/systemui: `0299634ef3abacd2110085a93bbd5ae8752c3950` on the same branch.
- Added Launcher3 `config.xml` aliases and icon-size array, plus source snapshots of `IconSizeSteps.kt`, `CellContentDimensions.kt`, `ClippedFolderIconLayoutRule.java`, `IconNormalizer.java`, `ShadowGenerator.java`. Targets: `com.hui.launcher.profile.IconSizeSteps`, `CellContentDimensions`, visibility factor and QSB geometry. In particular, `iconSize52dp` is a named **57dp drawable buffer**; visible factor is 0.92, overlap factor 1.125.
- Added framework `FontScaleConverterFactory.java` and `FontScaleConverterImpl.java` snapshots. Target: `com.hui.tokens.type.AndroidFontScaling` / `AndroidDensity` with forward/inverse table interpolation and linear out-of-range fallback.
- Sections C–G use locally authored Compose desktop implementations and the previously ported SystemUI tokens. They are **not direct source ports** of Keyguard, Spa, Quickstep or proprietary Pixel applications. Hardware and remote services are intentionally represented by local simulator state; fidelity exceptions are enumerated in `FIDELITY.md`.
