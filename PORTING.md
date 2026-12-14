# HUI OS Porting Provenance Ledger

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

### Section B — Launcher phone fallback foundation (partial)
- Source recorded by the previous session: `platform/packages/apps/Launcher3` on `android17-qpr2-release`.
- Preserved XMLs: `res/xml/device_profiles.xml` and `spec_fallback_{workspace,workspace_cell,hotseat,all_apps,all_apps_cell,folder}.xml`, copied from `scratch/aosp17qpr2/launcher/` to `hui-launcher/src/main/resources/launcher3/` with upstream copyright/license headers intact.
- Algorithms consulted from that cache: `responsive/SizeSpec.kt`, `responsive/ResponsiveSpec.kt` (`CalculatedResponsiveSpec`), `deviceprofile/parser/DisplayOption.kt`, `deviceprofile/HotseatProfileInitialValues.kt`, `WorkspaceProfile.kt`, `AllAppsProfile.kt`, `FolderProfile.kt`, `DeviceProfileBuilder.kt`, and `Utilities.java`.
- Targets: `com.hui.launcher.profile.{SizeSpec,AxisSpec,LauncherProfile,LauncherResources}`. Portrait phone fallback calculations are implemented. Direct font-metric fitting and landscape layout are desktop adaptations, documented in `FIDELITY.md`.
- Upstream branch/commit identity was not revalidated in this session: network lookup/download attempts failed. Snapshots preserve the handoff cache, not a newly pinned upstream revision. Pin the exact upstream commit before claiming source-exact fidelity.
- `LauncherState`, preferences, Compose workspace/drawer/overlays/recents/settings and vector wallpaper are local implementations, not copied Pixel Launcher UI. Material Symbols come from the already bundled licensed font. No proprietary app or wallpaper assets were added.
