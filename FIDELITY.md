# HUI OS Fidelity Ledger (Android 17 QPR2 · Pixel 10)

Every section from `PROGRESS.md` records its verification method, diff result, and any fidelity exceptions here.

## Section A
Status: `matched with exceptions` (verified on Pixel 10 `1080x2424`, `2.625f`, light/dark/`fontScale=1.3`)
- Reference checks:
  - `HuiDynamicColorEngine` (`SpecVersion.SPEC_2025`, `GOOGLE_BLUE=0xFF1B6EF3`) resolves `LightPrimary = #4C5E8B` matching AOSP `core/res/res/values/colors.xml` `system_primary_light`.
  - `QuantizerCelebi.quantize` -> `Score.score` verified extracting `0xFF00796B` from synthetic wallpaper pixels.
  - `AospInterpolators.Emphasized` sampled across `0/50/100/150/200/300ms` (exact two-segment `emphasized.xml` curve).
  - Official SIL OFL `GoogleSans.ttf`, `GoogleSansFlex.ttf`, `Roboto.ttf`, `MaterialSymbolsRounded.ttf` bundled; `8/8` AOSP audio `.ogg` assets fetched cleanly to `extracted/sounds/`.
- Exceptions logged:
  - Desktop JVM Skia host has no Android Emulator SurfaceFlinger RenderEngine shaders; blur renders via Skia `BlurEffect(radius, radius)` mirroring `ComposeBlurUtils.kt`.
  - Pixel-only proprietary clock font binary (`GoogleSansClock`) not extracted from a factory image yet; `GoogleSansFlex` variable axes (`wght`, `wdth`, `ROND`, `opsz`) stand in per Section 9.

## Section B
Status: `in progress` (B1 device profile math)

## Section C
Status: `not started`

## Section D
Status: `not started`

## Section E
Status: `not started`

## Section F
Status: `not started`

## Section G
Status: `not started`
