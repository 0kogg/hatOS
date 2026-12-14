# hatOS Port Progress (Android 17 QPR2 · SDK 37.2)

Statuses: `not started` | `in progress` | `ported` | `source verified` | `reference verified` | `matched with exceptions` | `blocked`

## Resume checkpoint — 2026-12-14
- Active preview now starts `HuiPhoneRoot` with the lockscreen, shared SystemUI/Settings state, launcher and local apps. The previous launcher-only milestone is saved in commit `3e68743`.
- Pinned and verified Launcher3, frameworks/base and SystemUI-library revisions in `reference/aosp/SOURCES.json`. All 15 source/resource hashes pass `scripts/verify-aosp-reference.ps1`.
- Corrected B1's drawable alias: `iconSize52dp` resolves to **57dp**, not 52dp. Pixel 10 fallback now uses a `150px` buffer / `138px` visible icon, `410px` initial hotseat reservation, `898px` QSB width and `2206px` QSB top. Added upstream icon stepping, normalized padding and nonlinear SP conversion; real text measurement confirms the nonlinear density reaches Compose's renderer.
- Added local widget picker/search, collision-checked placement, long-press move, grid-snapped resize handle, removal and persistence. Added edge-back feedback, bottom quick switch and swipe/hold navigation handling.
- Added functional desktop versions of C/D: lock/AOD, swipe/PIN/pattern/password flows with attempt lockout; split-gesture shade selection; QS toggles/details/edit/resize/reorder; brightness; notification expansion/swipe/reply; power/volume/media controls.
- Added E/F: searchable Settings categories with shared controls and developer options; calculator/history/scientific parser, local calls and messages, alarms/timer/stopwatch/laps, contacts, file samples and synthetic camera/gallery. The preview clock uses Asia/Ho_Chi_Minh; timers and alarms keep ticking after leaving Clock.
- All Apps now has alphabetical sections, a tap/drag index, profile-scoped search, and local Personal, Work and Private Space views. Overview has snapping cards and swipe-up dismissal. Consecutive quick-switch gestures follow the same task order until the user opens another surface or chooses an app directly.
- Recent Apps renders live previews of the current app models. Split screen opens from a recent card, supports a second app from recents or the app catalog, and can resume the pair with its previous divider position.
- Pattern unlock now accepts a drawn path. Preview calls can ring over the desktop phone or on its lockscreen, can be answered or declined, and time out to a missed call. Notifications add timed banners, grouping, and one-minute snooze.
- Messages supports thread search, reactions, and local gallery attachments. Camera adds a timed shutter, aspect ratio and grid controls.
- Workspace edit mode supports reordering first-page pins, dragging them into the folder or removal target, and moving folder members back to Home. Folder membership is saved.
- Overview task actions support screenshot review, PNG export, image sharing through the clipboard, and selection of app-provided text. Back swipes preview a rounded app window and cancel below the release threshold. Clock can show a daily Bedtime reminder.
- Verification covers 58 desktop captures and touch checks for workspace editing, Overview screenshots and text, back-gesture preview and cancellation, pattern unlock, and incoming calls.
- **B–G remain in progress** against their full fidelity checklists. Hardware and account services use local preview state. See `FIDELITY.md` for the remaining layout and behavior gaps.
- Remaining work includes device overlays and window insets, cross-page app dragging, drawer keyboard transitions, destination previews and window transitions, bubbles, and fuller Settings and app flows.

## Section A — Tokens, Theming, Typography, Sounds (foundation)
- [ ] A.1 Material You: dynamic color from wallpaper (`QuantizerCelebi`, `Score`, `Hct`, `TonalPalette`, `DynamicScheme`), light/dark, default `0xFF1B6EF3` seed, all `system_*` roles, themed icon tinting, M3 Expressive color & shape tokens | `source verified` (emulator/Pixel ref-diff pending) | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [ ] A.2 Typography: AOSP & Pixel type styles (`display`, `headline`, `title`, `body`, `label`, `Emphasized`), clock fonts, variable font axes using Google Sans & Google Sans Flex | `matched with exceptions` | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [ ] A.3 Shapes (including Expressive shape morphing), elevation, state layers, ripple specs, focus states, blur (`ComposeBlurUtils`, `34dp`) & translucency tokens | `matched with exceptions` | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [ ] A.4 Sounds & haptics: lock, unlock, charging, camera shutter, notification, volume tick, and `VibrationEffect` / `HapticFeedbackConstants` pulled via fetch script | `matched with exceptions` | [FIDELITY.md#section-a](FIDELITY.md#section-a)

## Section A2 — Material 3 Expressive
- [ ] A2.1 Spatial and effects springs across tiles, shade, launcher, dialogs and sheets | `source verified` (exact `ExpressiveMotionTokens` + `HuiScaledExpressiveMotionScheme`; ref-diff pending) | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [ ] A2.2 Expressive shapes and per-component morph timings | `source verified` (`ShapeTokens`, `SpaSettingsShapes`, `animateExpressiveCornerShapeAsState`) | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [ ] A2.3 Dynamic color roles and surface treatments in QS, notifications and Settings | `source verified` (`TileDefaults` + `ShadeColors` frosted panel roles) | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [ ] A2.4 Emphasized typography and source-derived variable font axes | `matched with exceptions` | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [ ] A2.5 Expressive controls, progress indicators, FABs, toolbars, dialogs and sheets | `source verified` (`HuiExpressiveComponents`, wavy progress, loading/split/toggle tokens; per-screen adoption tracked in B–G) | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [ ] A2.6 Shade, QS, launcher and lockscreen blur, depth and fallbacks | `matched with exceptions` (`BlurUtils` linear lerp + `aospSurfaceBlur` translucent fallback) | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [ ] A2.7 Per-surface component, shape and spring audit across B–G | `source verified` | [FIDELITY.md#section-a](FIDELITY.md#section-a)

## Section B — Launcher (Pixel Launcher look and behavior)
### B1. Grid and device profile
- [ ] B1.1 `InvariantDeviceProfile` & `DeviceProfile` exact math (columns/rows per bucket, cell size, icon size, text size, hotseat, page padding, insets, folder/all-apps/widget cell sizes; portrait, landscape, display size, font scale, rounding & extra space distribution) | `source verified` (Pixel APK RROs & ref-diff pending) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B2. Home screen workspace
- [ ] B2.1 Wallpaper behavior: parallax/scroll offset, zoom on state changes, blur & scrim levels, depth effects | `source verified` (`LauncherDepthTokens`, continuous `pager` parallax, `config_wallpaperMaxScale = 1.10`, `max_depth_blur_radius_enhanced = 30dp`, Skia blur/scrim; ref-diff pending) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.2 Page transitions: swipe between pages with overscroll, page indicator style, dot animation, spring | `source verified` (`PageIndicatorTokens` + two-phase `PageIndicatorDots` active pill stretch) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.3 Smartspace / At a Glance: container layout, date & weather row, spacing, typography, tap targets, transition to/from lockscreen position | `matched with exceptions` (AOSP workspace cell alignment & local date/weather; Pixel Smartspace APK layout & lockscreen shared-element transition pending) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.4 Search pill (QSB): size, corner radius, icon set, position & hotseat relationship, scale/fade on state changes | `matched with exceptions` (`QsbTokens`, `HotseatProfile` aligned visual pill with Search/Voice/Lens affordances; Pixel QSB APK resources & drawer scale/fade transition in B3) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.5 Hotseat: size, spacing, icon count, background, swipe-up affordance | `source verified` (`HotseatProfileMetrics.borderSpacePx` & `widthPx` symmetric alignment, landscape vertical bar) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.6 Icons: adaptive icon layers, Pixel icon mask, monochrome themed icons, shadows, notification dots, labels/ellipsis, pressed & drag preview | `matched with exceptions` (`ShadowGenerator` ambient/key drop shadow, `DotRenderer` `0.228f` dot + `#6DD58C`/`#C4EED0` colors, drag scale preview; per-app adaptive XML layers in F) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.7 Default workspace: Pixel default hotseat & folders using stock apps | `matched with exceptions` (uses stock AOSP/Pixel app subset & local default folder; proprietary Pixel default layout XML not committed) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.8 Long-press & shortcuts: `PopupContainerWithArrow` layout, arrow placement, shortcut rows, widgets/App info/Remove/Uninstall shortcuts, reveal/dismiss/drag-to-remove | `source verified` (`PopupTokens` `216dp`/`52dp`, `12x10dp` directional arrow, tiered shades, segmented radii, deep shortcuts, system header; tested in `B09_shortcuts` & touch suite) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.9 Edit mode: long-press empty space, Wallpaper & style, Widgets, Home settings, drag reorder/reflow, page add/remove, spring-loaded folders | `matched with exceptions` (`SpringLoadedState` / `EditModeState` scaled `16dp` rounded card + `2dp` border, peeking second page, root-coord cross-page drag/reorder/folder/remove; dynamic page add/remove & hover-open folder pending) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.10 Folders: open/close animation, title editing, page dots, grid, background, drag in/out, auto-naming | `matched with exceptions` (`ClippedFolderIconLayoutRule` circular preview placements, `FolderAnimationManager` `200ms` expand, `34dp` backdrop blur, `#EFEDED`/`#1F2020` colors, rename & move out; folder multi-page dots pending) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.11 Widgets: picker bottom sheet, search, expand/collapse, preview cells, resize handles + snapping, redesigned QPR Pixel widgets | `matched with exceptions` (`WidgetPickerTokens`, bottom-sheet container with drag handle & pill search, suggested carousel, expandable per-app accordion sections, `AppWidgetResizeFrameCompose` outline & cell snap; Pixel VIPs/AppWidgetHost deferred) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B3. All Apps
- [ ] B3.1 All Apps layout: sticky search pill, alphabetical list + fast scroller/bubble, predicted apps row, personal/work tabs, private space entry, headers, spacing | `source verified` (`AllAppsTokens`, `all_apps_bottom_sheet_background`, sticky `48dp` search field, `PersonalWorkSlidingTabStrip` pills + pause utility card, `128dp` predicted divider, `private_space_header`, `RecyclerViewFastScroller` + `75x62dp` popup bubble; ref-diff pending) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B3.2 All Apps transitions: swipe-up from home, scroll physics, swipe-down dismiss mapping, scrim & blur, search expand, IME handling | `matched with exceptions` (`600ms` open / `300ms` close `Emphasized` slide+fade transitions, continuous drag-down sheet dismiss & scrim; desktop JVM lacks Android IME insets) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B3.3 Search results UI: layout, categories, suggestions, empty states with local fake data | `source verified` (matching app grid, `20dp`/`4dp` grouped Settings shortcuts & web search cards, `40dp` top-offset outline empty search message; verified in `B06_search_empty`) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B4. Recents / Overview (Quickstep)
- [ ] B4.1 Task carousel: card size, aspect ratio, corner radius, spacing, snapping/scroll physics, overscroll, Clear all, task icon/title chip, swipe-up close | `source verified` (`OverviewTokens` `16dp` spacing, `28dp` corner radius, `48dp` action buttons, `0.73f/800f` dismiss spring, `190dp`/`60dp` empty state; ref-diff pending) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.2 Actions row: Screenshot, Select, Share layout & animation | `matched with exceptions` (Screenshot PNG capture + clipboard share + Select text dialog; native Android system sharesheet & lens OCR deferred) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.3 Split screen: split selection UI, divider behavior, app pair flow | `matched with exceptions` (`split_divider_inner_corner_radius = 12dp` black backdrop panes, draggable 30–70% divider, app pair resume & expand in desktop; WM Shell task isolation deferred) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.4 Quick switch: bottom-edge scrub between recent apps with velocity mapping | `source verified` (bottom-bar horizontal swipe quick-switch order preserved across tasks) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.5 Task thumbnails: scaling, clipping, rounded corners, transition from app | `source verified` (live recomposing task thumbnails clipped to `28dp` corners + PNG capture via `rememberGraphicsLayer`) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.6 App bubbles & bubble bar entry points in Launcher/SystemUI | `matched with exceptions` (`BubbleTokens` `72dp` bar / `36dp` icons / `28dp` expanded card anchored in `HuiPhoneRoot` + `Bubble` menu action on recent tasks; WM Shell physics deferred) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B5. App open/close and gesture transitions
- [ ] B5.1 `QuickstepTransitionManager`: icon-to-window expansion, scrim, icon fade, window radius, return-to-home contraction, finger-following swipe-up scaling | `matched with exceptions` (`QuickstepMotionTokens` `500ms`/`266ms`/`133ms` `Emphasized` `0.88f` scale + window alpha fade; continuous finger-tracking `SwipePipToHome` Animator deferred to G) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B5.2 Predictive back (back-to-home, cross-activity, cross-task) progress mappings | `matched with exceptions` (desktop edge swipe scaling + `40dp` corner radius + cancellation/commit verified in `G04_back_preview`) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B5.3 Shape/radius morph, cross-fades, staggers with Expressive motion | `source verified` (expressive spatial/effects spring + `AospInterpolators` active across surface & popup reveals) | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B6. Launcher settings and wallpaper/styles
- [ ] B6.1 Home settings screen (rotation, notification dots, suggestions) & Wallpaper & style picker (themed icons, color palettes, grid size, clock style) | `matched with exceptions` (Spa grouped cards, Home rotation toggle, Home/Lock segmented live preview, Material You tonal palette switcher, `4x4`/`5x5` grid; Pixel ThemePicker APK extract deferred) | [FIDELITY.md#section-b](FIDELITY.md#section-b)

## Section C — Lockscreen and Keyguard
- [ ] C.1 Clock: `DefaultClockController` (large stacked clock -> top-left shrink on notifications), lockscreen At a Glance, Pixel clock styles, wake/notif font-axis animation | `in progress` | [FIDELITY.md#section-c](FIDELITY.md#section-c)
- [ ] C.2 Layout: lockscreen status bar, notification shelf/stack, AOD clock & dimming, charging text/anim, unlock hint, bottom affordances, UDFPS ring & anim | `in progress` | [FIDELITY.md#section-c](FIDELITY.md#section-c)
- [ ] C.3 Bouncer: PIN, pattern, password layouts, keypad size/spacing, error shake, lockout messages, transitions | `in progress` | [FIDELITY.md#section-c](FIDELITY.md#section-c)
- [ ] C.4 Wake, unlock, lock animations, shade drag-down & dismissal thresholds, lockscreen blur/translucency | `in progress` | [FIDELITY.md#section-c](FIDELITY.md#section-c)

## Section D — SystemUI
### D1. Quick Settings
- [ ] D1.1 Brightness slider (`PlatformSlider`): `64dp` height / QPR2 shade brightness dimensions, `8dp` dragging radius, `4dp` end dot, live % replacing icon while dragging, haptics | `in progress` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D1.2 Tiles (`Tile.kt`, `CommonTile.kt`): anatomy, active/inactive/unavailable colors, `24dp`/`16dp` radii, dual target icon toggle vs detail, `verticalSquish` + bounce springs, long-press detail, label/secondary typography | `in progress` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D1.3 Layout (`PaginatedGridLayout` / `InfiniteGrid`): rows/columns, large/small tiles, `48dp` footer bar, pager transitions, real edit mode (drag reorder, add, remove, resize) | `in progress` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D1.4 Expanded & collapsed QS + Dual Shade (`config_dualShadeEnabledByDefault = true`, `0.75` split): header, date, carrier, privacy chip, battery, media player, expand animation | `in progress` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D1.5 Detail dialogs & panels: Internet, Bluetooth, DND, Screen record (with reactions), Flashlight, Dark theme, Battery Saver, Display | `in progress` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
### D2. Status bar and icons
- [ ] D2.1 Status bar & icons: height/padding, clock format, overflow/dot, `BatteryLayersDrawable` (`ViewportInsetLeft 4f`, `CanvasWidth 18f`, `TextSize 10f`, `VerticalNudge 1.5f`), `SignalDrawable`, Wi-Fi, airplane, hotspot, BT, alarm, DND, location, VPN, privacy chips, Live Update chips | `in progress` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
### D3. Notifications and shade
- [ ] D3.1 Templates: base, big text, inbox, messaging, media, call, progress, Live Updates/promoted, padding, inline reply, snooze/gear, swipe-to-dismiss, heads-up, grouping/summary, Silent/Conversations, clear-all, shelf | `in progress` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D3.2 Shade physics: pull-down, expansion, fling, overscroll continuous progress, QS vs notification split, shade blur | `in progress` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
### D4. Other SystemUI
- [ ] D4.1 Volume panel (collapsed & expanded sliders, ringer mode, media output), Power menu, Screenshot UI, Media controls, Screen pinning, Bubbles/bubble bar, Navigation bar / gesture pill / 3-button mode | `in progress` | [FIDELITY.md#section-d](FIDELITY.md#section-d)

## Section E — Settings
- [ ] E.1 Spa/SettingsLib layout system (`SpaBaseLayout`, `SpaSettingsDimension`, `MainSwitchBar`, `72dp` preference rows, homepage dimens, category grouping, collapsing toolbar, search, suggestions card) | `in progress` | [FIDELITY.md#section-e](FIDELITY.md#section-e)
- [ ] E.2 Real QPR2 subpages: Network & internet, Connected devices, Apps, Notifications, Battery, Storage, Sound & vibration, Display, Wallpaper & style, Accessibility, Privacy & security, Location, Passwords, System, About phone | `in progress` | [FIDELITY.md#section-e](FIDELITY.md#section-e)
- [ ] E.3 Developer options: USB config, window/transition/animator duration scales wired globally, layout bounds, pointer location, logging pickers, running services with memory bar | `in progress` | [FIDELITY.md#section-e](FIDELITY.md#section-e)

## Section F — Apps (Stock Pixel / AOSP QPR2 only)
- [ ] F.1 Pixel Camera (stock only, no mods): viewfinder, mode switcher, shutter/anims, zoom, flash/timer/ratio, settings, gallery transition | `in progress` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.2 Phone / Dialer & InCall: keypad, call log, contacts, favorites, incoming call (full screen + heads-up), in-call actions, call screen | `in progress` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.3 Messages: conversation list, thread, compose, reactions, attachments, search | `in progress` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.4 Clock: alarm, clock, timer, stopwatch, bedtime, centered FAB layout | `in progress` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.5 Calculator: portrait & landscape, full scientific pad, history, animations | `in progress` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.6 Files, Contacts, Photos/Gallery | `in progress` | [FIDELITY.md#section-f](FIDELITY.md#section-f)

## Section G — Gestures, Motion, Accessibility
- [ ] G.1 Navigation: bottom-pill swipe up, pause-for-recents, quick switch scrub, edge back + predictive back, assistant gesture, 3-button mode | `in progress` | [FIDELITY.md#section-g](FIDELITY.md#section-g)
- [ ] G.2 Global motion: AOSP interpolators & Expressive springs honoring dev scales & Remove animations | `in progress` | [FIDELITY.md#section-g](FIDELITY.md#section-g)
- [ ] G.3 Accessibility: content descriptions, TalkBack traversal, touch targets, large font (`1.3`, `2.0`) & display size, high contrast text, color correction, RTL mirroring | `in progress` | [FIDELITY.md#section-g](FIDELITY.md#section-g)
