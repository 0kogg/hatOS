# hatOS Fidelity Ledger (Android 17 QPR2 · Pixel 10)

Every section from `PROGRESS.md` records its verification method, diff result, and any fidelity exceptions here.

## Section A & A2
Status: `source verified` / `matched with exceptions` (verified via `:hui-tokens:test` + Pixel 10 `1080x2424`, `2.625f` headless captures `A01`–`A03`; emulator/Pixel screenshot-diff pending)
- Reference checks:
  - `HuiDynamicColorEngine` (`SpecVersion.SPEC_2025`, `GOOGLE_BLUE=0xFF1B6EF3`) resolves `LightPrimary = #4C5E8B` matching AOSP `core/res/res/values/colors.xml` `system_primary_light`, `underSurface = #000000`, and frosted translucent `ShadeColors` panel roles (`shadePanelTranslucent` / `shadePanelFallback`).
  - `QuantizerCelebi.quantize` -> `Score.score` verified extracting `0xFF00796B` from synthetic wallpaper pixels.
  - `AospInterpolators.Emphasized` sampled across `0/50/100/150/200/300ms` (exact two-segment `emphasized.xml` curve) + `PredictiveBack` (`0.1f, 0.1f, 0f, 1f` from `Easings.kt`).
  - `HuiMotionTokens` ports exact `ExpressiveMotionTokens` springs (`0.8f/380f`, `0.6f/800f`, `0.8f/200f`, `1.0f/1600f`, `1.0f/3800f`, `1.0f/800f`), wired via `HuiScaledExpressiveMotionScheme` honoring Developer Options animation scale (`0x -> snap()`) across tiles, shade, launcher parallax/cards, lockscreen clock, and predictive back.
  - `HuiShapes`, `SpaSettingsShapes`, `SpaSettingsDimens`, `CommonTileDimens`, `BlurTokens` (`BlurUtils.blurRadiusOfRatio` + `aospSurfaceBlur` fallback), and `HuiExpressiveComponents` (`LoadingIndicator`, `ContainedLoadingIndicator`, `LinearWavyProgressIndicator`, `CircularWavyProgressIndicator`, `ToggleButton`, `SplitButtonLayout`) verified in `:hui-tokens:test` and rendered in `A01`–`A02`.
  - Official SIL OFL `GoogleSans.ttf`, `GoogleSansFlex.ttf`, `Roboto.ttf`, `MaterialSymbolsRounded.ttf` bundled; `8/8` AOSP audio `.ogg` assets fetched cleanly to `extracted/sounds/`.
- Exceptions logged:
  - Desktop JVM Skia host has no Android Emulator SurfaceFlinger RenderEngine shaders; blur renders via Skia `BlurEffect(radius, radius)` mirroring `ComposeBlurUtils.kt`, falling back to translucent scrim tint via `aospSurfaceBlur` when blur is disabled (`highContrast`).
  - Pixel-only proprietary clock font binary (`GoogleSansClock`) not extracted from a factory image yet; `GoogleSansFlex` variable axes (`wght`, `wdth`, `ROND`, `opsz`) stand in per Section 9.
  - Physical hardware `Vibrator` haptics are modeled as AOSP constant/duration tokens (`VibrationEffectIds`, `HapticConstants`) with no desktop host vibration actuator.
  - Side-by-side Android 17 QPR2 Pixel/AOSP emulator screenshot comparison remains pending (`ANDROID_SDK` / emulator setup not yet present).

## Section B
Status: `in progress` (`B1.1` and `B2.1`–`B2.10` `source verified` / `matched with exceptions`; interactive drawer/overview/quickstep `B2.11` & `B3–B6` in progress; no Pixel screenshot-diff claim)

Implemented and checked:
- `SizeSpec` fixed/available/remainder/match-workspace rules, `CalculatedResponsiveSpec`, `DeviceProfileBuilder` (`insetPadding`, `calculateCellWidth`/`calculateCellHeight`, `widgetPadding`, `AllAppsProfile` & `FolderProfile` cell/icon metrics, `HotseatProfile` `borderSpace`/`qsbWidth`/`qsbVisualHeight` `63dp - 2*6dp`), and landscape `isVerticalBarLayout`/`isSeascape` ported from pinned Launcher3 commit `91b64952f67240db038e90bfeed2c7e297697d9c`.
- Phone grid buckets from `device_profiles.xml`; closest grid and three-neighbor inverse-distance icon interpolation (`100000 / distance^5`, capped to nearest option).
- Pixel 10 default horizontal axis: `workspacePadding=(43,0,43,424)`, `cellLayoutPadding=(28,19,28,28)`, gutter `14px`, cell `176x330px`; workspace icon buffer `150px` (`iconSize52dp` aliases to `57dp`), visible icon `138px`, `widgetPadding=(2,0)px`; QSB visual height `133px`, top `2207px`, width `898px`, `left=91px`; hotseat bar `409px`, `borderSpace=40px` at density `2.625`.
- Profile bounds across 9 configurations × 3 grid selections: Pixel 10, Pro XL, landscape, font scales `1.3`/`2.0`, display scale `1.25`, RTL, three-button navigation, and a compact 720×1280 display. Goldens and bounds assertions run via `:hui-launcher:verifyProfiles`, included in `check`.
- Local navigation/search/recent ordering/pin deduplication, preference persistence including Unicode folder names, and physical touch flows through `HuiHeadlessHost` for search pill, home navigation, app launch, folder open/outside dismissal, and workspace swipe-up.
- `B01`–`B21` cover launcher states including widgets, drawer profiles, live recent cards, both split orientations, and workspace editing. Symbol glyph geometry uses dp independent of font scale. Reference screenshot comparison remains pending.
- Upstream `IconSizeSteps` / `CellContentDimensions` reduction order and normalized drawable padding are ported. Framework `FontScaleConverterFactory` tables/interpolation and inverse conversion are applied through `AndroidDensity`; at scale 2.0, measured 30sp text is 91px high with Android scaling versus 144px with linear density (same font/2.0 physical density).
- Local clock/weather/calendar/music widget fixtures support search, placement, collision rejection, long-press move, resize-handle snapping, removal and preference persistence. Pointer verification confirms resizing from two to three columns.

- Exceptions and unfinished work:
  - `B2.1–B2.10` source-verified additions: `LauncherDepthTokens` (`config_wallpaperMaxScale=1.10`, `workspace_content_scale=0.97`, `max_depth_blur_radius_enhanced=30dp`), continuous `PageIndicatorDots` pill stretch (`6dp`/`4dp`/`128 alpha`), `ShadowGenerator` drop shadows, `DotRenderer` (`0.228f` dot ratio, `#6DD58C`/`#C4EED0`), anchored `PopupContainerWithArrow` (`216dp` card, `12x10dp` directional arrow, tiered shades, deep/system shortcuts), `ClippedFolderIconLayoutRule` circular preview placement, `OpenFolderPopup` (`34dp` backdrop blur, `#EFEDED`/`#1F2020`, `200ms` expand), and `SpringLoadedState` edit card with cross-page drag/reorder. Remaining B2 exceptions: Pixel-proprietary Smartspace/QSB APK layouts, per-app adaptive XML icon layers (deferred to Section F), Pixel default layout XML (omitted per proprietary rules), folder multi-page pagination dots, and QPR2 widget provider views (`B2.11`).
- Window insets are explicit desktop defaults (32dp top, 24dp gesture / 48dp button bottom), not measured Pixel cutout/window bounds. Phone fallback specs are used; Pixel resource overlays and tablet/foldable/desktop grid selection are not ported.
- Cell content uses bundled Roboto Skia metrics; Android emulator font/rasterizer parity has not been measured. Widgets use local providers and reserved workspace cells, not Android AppWidgetHost or exact QPR2 widget artwork.
- Wallpapers are original procedural vector fixtures. Skia `BlurEffect` approximates SurfaceFlinger blur radius on desktop (`30dp`/`34dp`). Date/time/weather/status icons use deterministic local state.
- All Apps has alphabetical sections, a tap/drag fast scroller with a letter bubble, sticky profile-scoped search, and suggestions. Work and Private Space are local catalog views with shared app data. Android profile isolation, keyboard transitions, and device drawer physics remain pending.
- Recent Apps has live cards and can capture a rendered card as a PNG. The review panel supports image or text sharing via the desktop clipboard. Select text exposes content from supported app models. Native task snapshots, system-wide text recognition, an Android share sheet, bubbles, and Quickstep window transitions remain open.
- Split screen uses two in-process app views. The divider supports a 30–70% range in portrait and landscape. Users can expand either pane or resume the pair from Overview during the same session. The app models retain their state. Android task isolation and persistent app pairs remain outside the desktop implementation.
- Wallpaper/grid/theme/dot/suggestion/widget preferences persist locally. Pixel palette selection remains unfinished. App content and shared status/lock/shade/settings are now connected through `HuiPhoneRoot`; native app/layout fidelity remains incomplete as described below.

## Section C
Status: `in progress` (desktop keyguard simulation)
- Implemented lockscreen date/weather, notification cards, large/compact clock variants, two font-width styles, charging text, flashlight action, swipe/tap unlock, sleep/wake and optional AOD. Clock uses bundled Google Sans Flex, not proprietary GoogleSansClock. Preview time updates in Asia/Ho_Chi_Minh; captures inject a fixed clock.
- PIN, password and tapped-node pattern modes validate documented preview credentials. Five failures cause a monotonic 30-second lockout; tests cover rejection, expiry and successful unlock. These are simulator controls, not a security boundary for the host computer.
- `C01`–`C05` cover lock notifications, large clock, PIN, AOD, and a pattern grid. The gesture connects crossed dots and supports individual dot selection through accessibility actions. Touch tests cover swipe and pattern unlock. Clock placement and font-axis transitions, biometrics, the notification shelf, error animation, and camera launch after unlock remain open.

## Section D
Status: `in progress` (shared desktop SystemUI)
- Added top pull gesture with configured 0.75 split: left opens notifications, right opens QS. Shared brightness, radios, theme, rotation, DND, battery saver and location controls affect Settings/status/launcher state. Values are simulated; no host hardware is changed.
- QS uses cached QPR2 tokens: 72dp tile height, 56dp icon target, 24dp active and 50dp inactive radii; 64dp brightness hit area, 40dp track, 52dp/4dp dragging thumb, 4dp end dot and 8dp dragging corner. Icon target toggles; labels/long press open details. Editor can add/remove/move/resize tiles using accessible controls. Direct tile drag reordering and source spring/squish behavior remain unfinished.
- Notification cards support expand/collapse, body truncation, progress, swipe dismissal, ongoing protection, clear-all and inline local message replies. The shade groups by app under Conversations, Notifications and Silent. New alerts can show a timed banner, and individual alerts can snooze for one minute. Template-specific rendering, promoted updates, and full media notification behavior remain open.
- Added local power/sleep/restart, ring/media/alarm volumes, ringer mode, sample media controls, Bluetooth/Internet details and recording indicator consent panel. Recording toggles an indicator only; it records no frames/audio. Battery drawing is a local renderer, not BatteryLayersDrawable. Bubbles, screenshot UI, pinning, output routing and real playback are unfinished.
- `D01`–`D06` plus landscape/RTL captures exercise shade, notifications, editor and detail/power/volume panels. Physical touches verify top-right invocation, tile toggle, brightness and close. Shade progress/settling is a desktop mapping, not source-exact fling/overscroll physics. Blur uses the existing 34dp Skia token on underlying launcher content.

## Section E
Status: `in progress` (connected local Settings)
- Added searchable category list, nested back stack and local subpages for all listed categories. Preference rows have a 72dp minimum and grow with text. Network/display/sound/notifications/location/security/navigation/accessibility controls share state with SystemUI and launcher.
- Build-number tapping unlocks developer options. Animation scale/removal, font/display scale, theme/high contrast, RTL, pointer crosshair and grid bounds are connected. USB selection/debugging and service memory are preview values. Preferences round-trip through atomic local writes with enum/value validation.
- `E01`–`E03`, large-font capture and touch-based theme changes are checked. Actual Spa/SettingsLib structure, collapsing toolbar, suggestion cards, permissions/default-app management, real storage/account services, independent Android animation scales and complete subpage parity remain unfinished. High contrast adjusts dynamic-color contrast; it does not implement Android's high-contrast glyph outline or color-correction pipeline.

## Section F
Status: `in progress` (functional local app models; native stock-app fidelity pending)
- Calculator: deterministic arithmetic/function parser, precedence, right-associative exponentiation, unary minus, factorial/percent, radians, history and domain/error handling. Numeric goldens and invalid expressions are checked. Basic/scientific controls remain reachable via scrolling on compact layouts; exact AOSP landscape keypad and animations remain unfinished.
- Phone supports keypad, favorites, call history and incoming calls with heads-up and locked views. Calls can be answered, declined, or allowed to time out. Messages includes conversation search across names, numbers, message text and photo titles, plus local attachments and per-message reactions. Both apps use simulated data.
- Clock supports alarms, timers, stopwatch laps, and a daily Bedtime reminder with a displayed sleep window. Clock ticking continues outside the app. Scheduled wake alarms from the bedtime screen, alarm editing/snooze/ringing, playback and persistence remain open.
- Contacts supports local search and call/message routing. Files uses sample documents and Camera creates synthetic gallery scenes. Camera provides zoom, front framing, grid, ratios, and a cancelable timed shutter. Flash and video recording controls simulate state. The preview does not use a webcam or produce encoded video.
- `F01`–`F12` render local apps and explicit disconnected mail/maps/browser pages. Screenshots and source-equivalence with stock Pixel/AOSP apps have not been measured. App data currently lives for the running preview session; launcher/system preferences persist.

## Section G
Status: `in progress` (desktop navigation/accessibility foundation)
- Added edge swipe-back with a finger-driven app scale and corner radius. Short swipes restore the app and longer swipes commit Back. Exact velocity mapping, rendering the destination activity during the gesture, assistant and bubbles remain open.
- Ported Android nonlinear SP tables through Compose Density, with round-trip and actual text-layout measurement checks. Font/display scale, RTL, dynamic contrast and diagnostics are connected. Semantic labels/progress/actions are present on key custom controls; full TalkBack traversal, Android accessibility services, focus audit and color correction remain unfinished.
- Custom transitions honor local animation scale/removal. Compose pager and Material internal animations are not yet globally governed by Android's separate window/transition/animator scale semantics. `G01`–`G03` capture large font, landscape shade and RTL/dark shade; no emulator pixel-match claim is made.
