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
Status: `in progress` (phone fallback math and interactive launcher prototype; no pixel-match claim)

Implemented and checked:
- `SizeSpec` fixed/available/remainder/match-workspace rules and `CalculatedResponsiveSpec` rounding, driven by checked-in fallback XML snapshots from the previous session's source cache.
- Phone grid buckets from `device_profiles.xml`; closest grid and three-neighbor inverse-distance icon interpolation (`100000 / distance^5`, capped to nearest option).
- Pixel 10 default horizontal axis: start/end `71px`, gutter `14px`, cell `176px`; workspace icon `137px`; QSB visual height `134px`, top `2206px`; initial hotseat reservation `397px` at density `2.625`.
- Profile bounds across 9 configurations × 3 grid selections: Pixel 10, Pro XL, landscape, font scales `1.3`/`2.0`, display scale `1.25`, RTL, three-button navigation, and a compact 720×1280 display. Goldens and bounds assertions run via `:hui-launcher:verifyProfiles`, included in `check`.
- Local navigation/search/recent ordering/pin deduplication, preference persistence including Unicode folder names, and physical touch flows through `HuiHeadlessHost` for search pill, home navigation, app launch, folder open/outside dismissal, and workspace swipe-up.
- `B01`–`B12` captures cover home, dark drawer, font scale 2.0, landscape, RTL, empty search, style settings, folder, shortcuts, overview and 4×4 grid. Symbol glyph geometry now uses dp independent of font scale. These are implementation captures; no reference screenshots or screenshot-diff score exist yet.

Exceptions and unfinished work:
- Window insets are explicit desktop defaults (32dp top, 24dp gesture / 48dp button bottom), not measured Pixel cutout/window bounds. Phone fallback specs are used; Pixel resource overlays and tablet/foldable/desktop grid selection are not ported. Landscape uses a desktop side-dock adaptation, without Android seascape/cutout placement.
- Cell content fits bundled Roboto Skia font metrics with direct icon shrinking; Android's exact `IconSizeSteps`, normalized drawable padding and nonlinear SP conversion remain unported. Folder/all-apps/widget geometry is exposed by the profile; the folder popup is a simplified local layout, not Launcher3's folder renderer.
- Wallpapers are original vector fixtures. Zoom and parallax are approximate; blur, depth effects, spring/overscroll mappings and finger-following transitions are not ported. Pages use Compose pager behavior. Date/time/weather/status icons are deterministic sample data.
- Icons use Material Symbols inside circles, with optional dynamic tint and a sample notification dot. Adaptive layers, Pixel artwork/mask/shadows, real notification state, stock default workspace, and drag previews remain unported.
- Long press opens a centered local action panel; `PopupContainerWithArrow` geometry, deep shortcuts, widgets, drag reorder/remove/uninstall and folder drag behavior remain unported. Pinning can add overflow pages; the second page is a local app catalogue fixture.
- All apps supports sticky local filtering and suggestions. Fast scroller, work/personal tabs, private space, keyboard/IME transition mapping and exact drawer physics remain unported.
- Recents contains local app-symbol cards with open/close/clear actions. Task snapshots, source-derived card sizing/snapping, split screen, screenshot/select/share, quick switch, bubbles and icon/window/predictive-back transitions remain unported.
- Wallpaper/grid/theme/dot/suggestion preferences persist locally. Pixel palette selection, clock styles and rotation controls remain unported. App content is a Section F placeholder and the status/navigation chrome is temporary until Sections D/G.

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
