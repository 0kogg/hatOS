# HUI OS Port Progress (Android 17 QPR2 · SDK 37.2)

Statuses: `not started` | `in progress` | `ported` | `verified` | `blocked`

## Resume checkpoint — 2026-12-14
- Active preview now launches `:hui-launcher` rather than the token specimen sheet. Section A captures remain available through `verifyScreens`.
- Implemented phone-grid selection with three-neighbor inverse-distance icon interpolation, XML-driven fallback axis calculations, QSB/hotseat spacing, folder/all-apps geometry, widget spacing, landscape side dock, and physical cell bounds with RTL mirroring.
- Added an interactive launcher prototype: workspace pages, app drawer/filtering, folder rename, pin/remove shortcuts, simple recents, wallpaper/theme/grid settings and saved preferences.
- Verification: `gradlew.bat check :hui-os:verifyScreens` passed. This covers 27 profile/grid combinations, preference round-trip, state navigation, touch-based drawer/home/app/folder/swipe flows, and 15 implementation captures (`A01`–`A03`, `B01`–`B12`).
- **Section B remains in progress**: no Pixel screenshot diff was performed. Exact Android font scaling/icon stepping, device overlays, Launcher3 gestures/physics, adaptive artwork, widgets, drag/drop and Quickstep transitions remain outstanding. Sections C–G have not been ported to the active build; app destinations remain explicit placeholders.
- Next: finish B1 against pinned upstream resources and real reference captures, then replace B2/B3/B4 prototype behavior with source-derived implementations. See `FIDELITY.md` Section B for the concrete exceptions.

## Section A — Tokens, Theming, Typography, Sounds (foundation)
- [x] A.1 Material You: dynamic color from wallpaper (`QuantizerCelebi`, `Score`, `Hct`, `TonalPalette`, `DynamicScheme`), light/dark, default `0xFF1B6EF3` seed, all `system_*` roles, themed icon tinting, M3 Expressive color & shape tokens | `verified` | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [x] A.2 Typography: AOSP & Pixel type styles (`display`, `headline`, `title`, `body`, `label`, `Emphasized`), clock fonts, variable font axes using Google Sans & Google Sans Flex | `verified` | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [x] A.3 Shapes (including Expressive shape morphing), elevation, state layers, ripple specs, focus states, blur (`ComposeBlurUtils`, `34dp`) & translucency tokens | `verified` | [FIDELITY.md#section-a](FIDELITY.md#section-a)
- [x] A.4 Sounds & haptics: lock, unlock, charging, camera shutter, notification, volume tick, and `VibrationEffect` / `HapticFeedbackConstants` pulled via fetch script | `verified` | [FIDELITY.md#section-a](FIDELITY.md#section-a)

## Section B — Launcher (Pixel Launcher look and behavior)
### B1. Grid and device profile
- [ ] B1.1 `InvariantDeviceProfile` & `DeviceProfile` exact math (columns/rows per bucket, cell size, icon size, text size, hotseat, page padding, insets, folder/all-apps/widget cell sizes; portrait, landscape, display size, font scale, rounding & extra space distribution) | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B2. Home screen workspace
- [ ] B2.1 Wallpaper behavior: parallax/scroll offset, zoom on state changes, blur & scrim levels, depth effects | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.2 Page transitions: swipe between pages with overscroll, page indicator style, dot animation, spring | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.3 Smartspace / At a Glance: container layout, date & weather row, spacing, typography, tap targets, transition to/from lockscreen position | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.4 Search pill (QSB): size, corner radius, icon set, position & hotseat relationship, scale/fade on state changes | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.5 Hotseat: size, spacing, icon count, background, swipe-up affordance | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.6 Icons: adaptive icon layers, Pixel icon mask, monochrome themed icons, shadows, notification dots, labels/ellipsis, pressed & drag preview | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.7 Default workspace: Pixel default hotseat & folders using stock apps | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.8 Long-press & shortcuts: `PopupContainerWithArrow` layout, arrow placement, shortcut rows, widgets/App info/Remove/Uninstall shortcuts, reveal/dismiss/drag-to-remove | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.9 Edit mode: long-press empty space, Wallpaper & style, Widgets, Home settings, drag reorder/reflow, page add/remove, spring-loaded folders | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.10 Folders: open/close animation, title editing, page dots, grid, background, drag in/out, auto-naming | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B2.11 Widgets: picker bottom sheet, search, expand/collapse, preview cells, resize handles + snapping, redesigned QPR Pixel widgets | `not started` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B3. All Apps
- [ ] B3.1 All Apps layout: sticky search pill, alphabetical list + fast scroller/bubble, predicted apps row, personal/work tabs, private space entry, headers, spacing | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B3.2 All Apps transitions: swipe-up from home, scroll physics, swipe-down dismiss mapping, scrim & blur, search expand, IME handling | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B3.3 Search results UI: layout, categories, suggestions, empty states with local fake data | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B4. Recents / Overview (Quickstep)
- [ ] B4.1 Task carousel: card size, aspect ratio, corner radius, spacing, snapping/scroll physics, overscroll, Clear all, task icon/title chip, swipe-up close | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.2 Actions row: Screenshot, Select, Share layout & animation | `not started` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.3 Split screen: split selection UI, divider behavior, app pair flow | `not started` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.4 Quick switch: bottom-edge scrub between recent apps with velocity mapping | `not started` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.5 Task thumbnails: scaling, clipping, rounded corners, transition from app | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B4.6 App bubbles & bubble bar entry points in Launcher/SystemUI | `not started` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B5. App open/close and gesture transitions
- [ ] B5.1 `QuickstepTransitionManager`: icon-to-window expansion, scrim, icon fade, window radius, return-to-home contraction, finger-following swipe-up scaling | `not started` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B5.2 Predictive back (back-to-home, cross-activity, cross-task) progress mappings | `not started` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
- [ ] B5.3 Shape/radius morph, cross-fades, staggers with Expressive motion | `not started` | [FIDELITY.md#section-b](FIDELITY.md#section-b)
### B6. Launcher settings and wallpaper/styles
- [ ] B6.1 Home settings screen (rotation, notification dots, suggestions) & Wallpaper & style picker (themed icons, color palettes, grid size, clock style) | `in progress` | [FIDELITY.md#section-b](FIDELITY.md#section-b)

## Section C — Lockscreen and Keyguard
- [ ] C.1 Clock: `DefaultClockController` (large stacked clock -> top-left shrink on notifications), lockscreen At a Glance, Pixel clock styles, wake/notif font-axis animation | `not started` | [FIDELITY.md#section-c](FIDELITY.md#section-c)
- [ ] C.2 Layout: lockscreen status bar, notification shelf/stack, AOD clock & dimming, charging text/anim, unlock hint, bottom affordances, UDFPS ring & anim | `not started` | [FIDELITY.md#section-c](FIDELITY.md#section-c)
- [ ] C.3 Bouncer: PIN, pattern, password layouts, keypad size/spacing, error shake, lockout messages, transitions | `not started` | [FIDELITY.md#section-c](FIDELITY.md#section-c)
- [ ] C.4 Wake, unlock, lock animations, shade drag-down & dismissal thresholds, lockscreen blur/translucency | `not started` | [FIDELITY.md#section-c](FIDELITY.md#section-c)

## Section D — SystemUI
### D1. Quick Settings
- [ ] D1.1 Brightness slider (`PlatformSlider`): `64dp` height / QPR2 shade brightness dimensions, `8dp` dragging radius, `4dp` end dot, live % replacing icon while dragging, haptics | `not started` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D1.2 Tiles (`Tile.kt`, `CommonTile.kt`): anatomy, active/inactive/unavailable colors, `24dp`/`16dp` radii, dual target icon toggle vs detail, `verticalSquish` + bounce springs, long-press detail, label/secondary typography | `not started` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D1.3 Layout (`PaginatedGridLayout` / `InfiniteGrid`): rows/columns, large/small tiles, `48dp` footer bar, pager transitions, real edit mode (drag reorder, add, remove, resize) | `not started` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D1.4 Expanded & collapsed QS + Dual Shade (`config_dualShadeEnabledByDefault = true`, `0.75` split): header, date, carrier, privacy chip, battery, media player, expand animation | `not started` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D1.5 Detail dialogs & panels: Internet, Bluetooth, DND, Screen record (with reactions), Flashlight, Dark theme, Battery Saver, Display | `not started` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
### D2. Status bar and icons
- [ ] D2.1 Status bar & icons: height/padding, clock format, overflow/dot, `BatteryLayersDrawable` (`ViewportInsetLeft 4f`, `CanvasWidth 18f`, `TextSize 10f`, `VerticalNudge 1.5f`), `SignalDrawable`, Wi-Fi, airplane, hotspot, BT, alarm, DND, location, VPN, privacy chips, Live Update chips | `not started` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
### D3. Notifications and shade
- [ ] D3.1 Templates: base, big text, inbox, messaging, media, call, progress, Live Updates/promoted, padding, inline reply, snooze/gear, swipe-to-dismiss, heads-up, grouping/summary, Silent/Conversations, clear-all, shelf | `not started` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
- [ ] D3.2 Shade physics: pull-down, expansion, fling, overscroll continuous progress, QS vs notification split, shade blur | `not started` | [FIDELITY.md#section-d](FIDELITY.md#section-d)
### D4. Other SystemUI
- [ ] D4.1 Volume panel (collapsed & expanded sliders, ringer mode, media output), Power menu, Screenshot UI, Media controls, Screen pinning, Bubbles/bubble bar, Navigation bar / gesture pill / 3-button mode | `not started` | [FIDELITY.md#section-d](FIDELITY.md#section-d)

## Section E — Settings
- [ ] E.1 Spa/SettingsLib layout system (`SpaBaseLayout`, `SpaSettingsDimension`, `MainSwitchBar`, `72dp` preference rows, homepage dimens, category grouping, collapsing toolbar, search, suggestions card) | `not started` | [FIDELITY.md#section-e](FIDELITY.md#section-e)
- [ ] E.2 Real QPR2 subpages: Network & internet, Connected devices, Apps, Notifications, Battery, Storage, Sound & vibration, Display, Wallpaper & style, Accessibility, Privacy & security, Location, Passwords, System, About phone | `not started` | [FIDELITY.md#section-e](FIDELITY.md#section-e)
- [ ] E.3 Developer options: USB config, window/transition/animator duration scales wired globally, layout bounds, pointer location, logging pickers, running services with memory bar | `not started` | [FIDELITY.md#section-e](FIDELITY.md#section-e)

## Section F — Apps (Stock Pixel / AOSP QPR2 only)
- [ ] F.1 Pixel Camera (stock only, no mods): viewfinder, mode switcher, shutter/anims, zoom, flash/timer/ratio, settings, gallery transition | `not started` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.2 Phone / Dialer & InCall: keypad, call log, contacts, favorites, incoming call (full screen + heads-up), in-call actions, call screen | `not started` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.3 Messages: conversation list, thread, compose, reactions, attachments, search | `not started` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.4 Clock: alarm, clock, timer, stopwatch, bedtime, centered FAB layout | `not started` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.5 Calculator: portrait & landscape, full scientific pad, history, animations | `not started` | [FIDELITY.md#section-f](FIDELITY.md#section-f)
- [ ] F.6 Files, Contacts, Photos/Gallery | `not started` | [FIDELITY.md#section-f](FIDELITY.md#section-f)

## Section G — Gestures, Motion, Accessibility
- [ ] G.1 Navigation: bottom-pill swipe up, pause-for-recents, quick switch scrub, edge back + predictive back, assistant gesture, 3-button mode | `not started` | [FIDELITY.md#section-g](FIDELITY.md#section-g)
- [ ] G.2 Global motion: AOSP interpolators & Expressive springs honoring dev scales & Remove animations | `not started` | [FIDELITY.md#section-g](FIDELITY.md#section-g)
- [ ] G.3 Accessibility: content descriptions, TalkBack traversal, touch targets, large font (`1.3`, `2.0`) & display size, high contrast text, color correction, RTL mirroring | `not started` | [FIDELITY.md#section-g](FIDELITY.md#section-g)
