# hatOS Bug Ledger (bug-team owned)

Report-only for the apps-layer run. A separate bug team owns fixes. Every entry is append-only for this run; only the bug team changes `Status` afterwards, except the documented exceptions in the RUN SCOPE OVERRIDE (superseded by port / blocking patch / code written this run).

Severity: **S1** crash/data loss/blocks use · **S2** feature broken or wrong behavior · **S3** wrong state sync across surfaces · **S4** visual/layout/motion defect · **S5** minor/cosmetic/accessibility polish.

Audit host: `HuiHeadlessHost` Pixel 10 (1080x2424, 2.625f, fontScale 1.0) unless stated, captures under ignored `hui-os/build/settings-audit/`, harness `hui-os/src/test/kotlin/com/hui/os/SettingsAudit.kt` (`.\gradlew.bat :hui-os:auditSettings`).

---

## BUG-001 — Build is broken by duplicate keyguard composables (S1)
- **Area**: out-of-scope: keyguard/SystemUI build (blocks all in-scope work)
- **Severity**: S1
- **Title**: `hui-systemui` does not compile: `LockScreen` / `CredentialScreen` declared both in `SystemUiScreen.kt` and in the untracked `KeyguardAndBouncer.kt`
- **Repro steps**: clean checkout at `f681e79` with the untracked `hui-systemui/src/main/kotlin/com/hui/systemui/KeyguardAndBouncer.kt` present; run `.\gradlew.bat :hui-systemui:compileKotlin`.
- **Expected**: compiles (functional expectation; the untracked file is a keyguard port that replaces the old composables).
- **Actual**: `e: SystemUiScreen.kt:66 Overload resolution ambiguity`, `:400 Conflicting overloads: fun LockScreen(...)`, `:433 Conflicting overloads: fun CredentialScreen(...)`. Build fails, so no app-layer test can run.
- **Suspected cause** (hypothesis): a previous batch added the AOSP keyguard/bouncer port as a new file but never removed the older private `LockScreen`, `CredentialScreen`, `PatternGrid` from `SystemUiScreen.kt`.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. **Blocking patch applied by apps run** (exception b): removed the three superseded private composables from `SystemUiScreen.kt` so `SystemUiLayer` resolves to the new port. Bug team to confirm the new bouncer is intended and finish reviewing it.

## BUG-002 — "Notification history" leaves Settings and opens the shade (S2)
- **Area**: Settings / Notifications
- **Severity**: S2
- **Title**: Tapping *Notification history* opens the notification shade on top of Settings instead of a Settings screen
- **Repro steps**: Preview, Pixel 10, light, fontScale 1.0 → Settings → Notifications → tap *Notification history*.
- **Expected**: a Settings notification-history page (AOSP `com.android.settings.notification.NotificationHistoryFragment`, `res/xml/notification_history.xml`). Opening SystemUI is not a Settings row action.
- **Actual**: `system.openShade(NOTIFICATIONS)` sets `shadeProgress=1.0` while `settings` stays the foreground app; the shade covers Settings (capture `B3_shadeOverSettings.png`, log `B3 after 'Notification history' tap: shadeProgress=1.0 ... settingsStillForeground=settings`).
- **Suspected cause** (hypothesis): `hui-settings/src/main/kotlin/com/hui/settings/SettingsScreen.kt` notifications page calls `system.openShade(...)` as the row action.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope Settings port (the port replaces this page).

## BUG-003 — Network rows hijack the Quick Settings detail panel (S2/S3)
- **Area**: Settings / Network & internet
- **Severity**: S3
- **Title**: Tapping the connected network row sets the global `detailTile` instead of opening a Settings network-detail screen
- **Repro steps**: Settings → Network & internet → tap *Home Wi-Fi*.
- **Expected**: Settings network detail sheet/screen (`WifiNetworkDetailsFragment`); the QS Internet detail panel belongs to the shade and must not be opened from inside Settings.
- **Actual**: `detailTile=internet` is set while `page=network` and `shadeProgress=0`; the QS detail panel renders over the running Settings app (capture `B2_detailOverSettings.png`).
- **Suspected cause** (hypothesis): row onClick in `SettingsScreen.kt` sets `system.detailTile="internet"`.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope Settings port.

## BUG-004 — Airplane mode does not gate the radios or the Internet tile (S3)
- **Area**: Settings / Network & internet + Quick Settings + status bar
- **Severity**: S3
- **Title**: Enabling airplane mode leaves Wi-Fi on and the Internet tile active
- **Repro steps**: Settings → Network & internet → tap *Airplane mode* (Wi-Fi and mobile data on beforehand).
- **Expected**: AOSP `AirplaneModeEnabler` turns off Wi-Fi/cellular/BT radios (the user's stored preferences are preserved and restored on exit). QS Internet tile must show no connectivity and the status bar must replace Wi-Fi/cellular with the airplane icon.
- **Actual**: `airplane=true`, `wifi` stays `true`, `tileActive("internet")=true` (log `B5`). The only effect is a boolean; nothing gates Wi-Fi, mobile data, Bluetooth, or the tiles.
- **Suspected cause** (hypothesis): `SystemUiState.airplane` is a plain flag; `tileActive`/`toggleTile` and the status strip do not consult it.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. (Port consumes the same shared state; this needs a state-model fix owned by the bug team.)

## BUG-005 — Duplicate entries in the Settings back stack (S2)
- **Area**: Settings / navigation
- **Severity**: S2
- **Title**: Opening the same page twice pushes two identical entries; Back needs two presses to leave it
- **Repro steps**: `settings.open("display")` twice (also reachable by tapping a row that targets the current page), then press Back.
- **Expected**: `SettingsActivity`/`Fragment` navigation replaces or ignores a duplicate destination (single instance per destination).
- **Actual**: stack becomes `[display, display]` (log `B4`); one Back leaves you on the same page.
- **Suspected cause** (hypothesis): `SettingsState.open` always appends.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope navigation port.

## BUG-006 — Build-number tapping has no per-tap feedback (S2)
- **Area**: Settings / About phone
- **Severity**: S2
- **Title**: Taps 1–6 on *Build number* show no toast; the developer-options toast appears only after enabling
- **Repro steps**: Settings → About phone → tap *Build number* three times, then six more.
- **Expected**: AOSP `BuildNumberPreferenceController`: a toast on every tap — "You are now N steps away from being a developer." until the 7th, then "You are now a developer!"; after that the preference is disabled and shows a summary instead of tapping again.
- **Actual**: after 3 taps `buildTaps=3, developerOptions=false, toast=null`; after 9 taps `toast="Developer options enabled"` (log `B8`). No remaining-steps message, no disable state.
- **Suspected cause** (hypothesis): `SystemUiState.tapBuild()` only sets `toast` at the threshold.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope About-phone port.

## BUG-007 — "Display size and text" navigates to the Accessibility page it lives on (S2)
- **Area**: Settings / Display and Accessibility
- **Severity**: S2
- **Title**: *Display size and text* opens `accessibility` (a different top-level page) instead of a font/display-size screen
- **Repro steps**: Settings → Display → tap *Display size and text*.
- **Expected**: AOSP launches `TextReadingPreferencesActivity`/`TextAndDisplaySettings` (font size, display size, bold text, high-contrast text previews inside one screen).
- **Actual**: `page=accessibility`, i.e. the row leaves Display for the Accessibility top level, and the font/display sliders are buried there (log `B6`).
- **Suspected cause** (hypothesis): `state.open("accessibility")` hardcoded in the Display page.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope Display/Accessibility port.

## BUG-008 — Scroll offset is shared between Settings pages (S4)
- **Area**: Settings / all subpages
- **Severity**: S4
- **Title**: Opening another page reuses the previous page's scroll state
- **Repro steps**: scroll a long page (Display, Accessibility) down, then open another long page.
- **Expected**: each destination keeps its own scroll position (AOSP keeps a `RecyclerView` per fragment/back-stack entry and restores it on return).
- **Actual**: a single `rememberScrollState()` call site is shared by every page in `SettingsScreen.kt`, so the new page opens at the old page's offset.
- **Suspected cause** (hypothesis): one unkeyed `rememberScrollState()` around the shared `when(page)` body.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope port (per-page LazyListState).

## BUG-009 — Last preference row is obscured by the gesture bar (S4)
- **Area**: Settings / all pages
- **Severity**: S4
- **Title**: No bottom inset; at fontScale 2.0 the final row is cut by the navigation pill
- **Repro steps**: Settings at fontScale 2.0, scroll to the bottom (capture `A1_home_font20.png`).
- **Expected**: edge-to-edge with `navigationBars` + `displayCutout` insets and `clipToPadding=false`; final content clears the gesture bar (AOSP Settings `EdgeToEdgeUtils`).
- **Actual**: hardcoded `padding(top = 40.dp, bottom = 36.dp)`; content runs under the pill.
- **Suspected cause** (hypothesis): fixed padding in `SettingsScreen`.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope port.

## BUG-010 — Sound: ringer mode choices do not change sound behavior (S2)
- **Area**: Settings / Sound & vibration
- **Severity**: S2
- **Title**: Selecting Vibrate/Silent stores a string but does not mute ring/notification streams or the Sound tile semantics
- **Repro steps**: Settings → Sound & vibration → select *Silent*; then check the QS Sound tile and an incoming preview call.
- **Expected**: AOSP `RingerModeAffectedVolumePreferenceController` sets the `AudioManager` ringer mode; media continues, ring/notification are silenced, tile shows Silent, DND-independent.
- **Actual**: only `ringerMode = "Silent"`; `tileActive("volume")` is `ringerMode == "Ring"` so the tile turns off, but ring volume, DND and head-up notification behavior are unchanged.
- **Suspected cause** (hypothesis): no ringer-mode effect in `SystemUiState`/`postNotification`.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. (Port renders the real radio list; state effect is bug-team owned.)

## BUG-011 — Search cannot find individual settings (S2)
- **Area**: Settings / search
- **Severity**: S2
- **Title**: Searching "font" reports "No settings found" although Display has a font-size control
- **Repro steps**: open Settings, type `font` into search (capture `A4_search_font.png`).
- **Expected**: AOSP `SettingsIntelligence` indexes every preference key/title/summary (`SearchIndexableRaw`), ranks results and deep-links to the exact row with a highlight.
- **Actual**: only 15 category titles/subtitles are filtered; per-setting entries, recents, ranking and deep links do not exist.
- **Suspected cause** (hypothesis): `SettingsCategories.all.filter { title+subtitle }` in `SettingsScreen.kt`.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope search port.

## BUG-012 — Battery page exposes a fake "Simulate charging" control (S2)
- **Area**: Settings / Battery
- **Severity**: S2
- **Title**: Non-stock control fakes a hardware charging state inside the stock Battery page
- **Repro steps**: Settings → Battery → tap *Simulate charging*.
- **Expected**: AOSP `PowerUsageSummary` has Battery Saver, Battery percentage, adaptive preferences and usage; charging state comes from the battery service.
- **Actual**: a debug-only toggle labelled "Simulate charging" flips `system.charging`, and the page shows a charge-level progress bar in place of the real usage breakdown.
- **Suspected cause** (hypothesis): preview scaffolding left in the page body.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Fidelity mismatch logged in FIDELITY.md as well; superseded by the in-scope Battery port.

## BUG-013 — Screen-lock mode changes with no credential flow (S2)
- **Area**: Settings / Security & privacy
- **Severity**: S2
- **Title**: Selecting a screen-lock type applies it instantly without confirm/enter/verify steps
- **Repro steps**: Settings → Security & privacy → choose *PIN*.
- **Expected**: AOSP `ChooseLockGeneric` → `ChooseLockPin`/`ChooseLockPassword`/`ChooseLockPattern`, with confirm step, credential storage via the bouncer, and "Screen lock changed" toast; cancelling leaves the previous lock.
- **Actual**: `system.securityMode = mode` immediately; no confirmation, no cancel path, and the preview credential stays the hardcoded one.
- **Suspected cause** (hypothesis): radio rows assigned directly.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope Security port.

## BUG-014 — Developer options animation scales are a single shared value (S2)
- **Area**: Settings / Developer options
- **Severity**: S2
- **Title**: Only one "Animator duration scale" exists; window/transition scales and the OS-level "Remove animations" pairing are missing
- **Repro steps**: Settings → System → Developer options.
- **Expected**: AOSP `WindowAnimationScalePreferenceController`, `TransitionAnimationScalePreferenceController`, `AnimatorDurationScalePreferenceController` (each 0x/0.5x/1x/…/10x, "Animation off"), plus the Accessibility "Remove animations" override.
- **Actual**: one `animationScale` radio list, hardcoded to 0/0.5/1/1.5/2/5x, wired through `effectiveAnimationScale`.
- **Suspected cause** (hypothesis): single preview field in `SystemUiState`.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope Developer-options port (shared-state fields added additively).

## BUG-015 — "Running services" is static sample text (S2)
- **Area**: Settings / Developer options
- **Severity**: S2
- **Title**: Running services row is a text paragraph with a fixed memory bar, no process list
- **Repro steps**: Settings → Developer options → observe "Running services · 2.4 GB of 12 GB used (sample)".
- **Expected**: AOSP `RunningServicesFragment` (process list grouped by app, memory bar per app, "Show cached processes", stop action).
- **Actual**: static text + 20% wavy bar.
- **Suspected cause** (hypothesis): placeholder body.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope Developer-options port.

## BUG-016 — Settings homepage rows are not grouped into the Expressive cards (S4)
- **Area**: Settings / homepage
- **Severity**: S4
- **Title**: No category cards, no icon containers, no row dividers and no live summaries on the homepage
- **Repro steps**: open Settings (capture `A1_home.png`).
- **Expected**: AOSP QPR2 `top_level_settings_expressive.xml` + `SettingsTheme` (`settingslib_expressive_untitled_preference_category`, 20dp outer / 4dp inner radii, 2dp group spacing), `ic_homepage_*` colored 40dp icon containers, 88sp row min height, 72dp search bar at 28dp radius.
- **Actual**: flat list of 72dp rows, raw 24dp glyphs in `onSurfaceVariant`, 56dp outline search field, no grouping.
- **Suspected cause** (hypothesis): early preview layout in `SettingsScreen.kt`.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope homepage port.

## BUG-017 — About phone shows a project "Port status" row (S5)
- **Area**: Settings / About phone
- **Severity**: S5
- **Title**: *Port status* exposes repository documentation inside the emulated stock surface
- **Repro steps**: Settings → About phone.
- **Expected**: stock About phone rows only (device name, model, Android version, build, etc.).
- **Actual**: extra "Port status — See PROGRESS.md and FIDELITY.md" row.
- **Suspected cause** (hypothesis): developer note left visible.
- **Found in**: `f681e79`, 2026-12-15.
- **Status**: open. Superseded by the in-scope About-phone port.

---

## Apps-layer audit re-run — 2026-12-15 (Settings port batch 1)

Harness `.\gradlew.bat :hui-os:auditSettings` re-run against the ported Settings (captures in ignored `hui-os/build/settings-audit/`). Per RUN SCOPE OVERRIDE exception (a), the following entries are **superseded by port** in the code the port replaced; bug team owns final confirmation/closure:

- **BUG-002** (notification history opened shade): superseded — audit B3 log `shadeProgress=0.0`, opens `notificationHistory` page in Settings.
- **BUG-003** (network row hijacked QS detail): superseded — audit B2 log `detailTile=null, page=networkDetail, shadeProgress=0.0`.
- **BUG-005** (duplicate back-stack entries): superseded — audit B4 log `stack=[display]` after double open.
- **BUG-006** (build-number toasts): superseded — audit B8 log `buildTaps=3 … toast=You are now 4 steps away from being a developer.`, after 9 taps `buildTaps=7, toast=You are now a developer!`; row disables once enabled.
- **BUG-007** (Display size and text → accessibility): superseded — audit B6 log `page=displaySizeText`.
- **BUG-008** (shared scroll offset): superseded — per-page `LazyListState`; capture `B7_about_after_scrolled_display.png` shows About at top after scrolling Display.
- **BUG-009** (last row under gesture bar): superseded in code — `LazyColumn` bottom padding + `WindowInsets.navigationBars` padding. Caveat: desktop headless host reports a 0 navigation-bars inset, so clearance in captures relies on the 24dp list bottom padding; bug team to confirm on a real inset host.
- **BUG-011** (search): superseded — capture `A4_search_font.png` returns "Font size" and "Display size and text" deep links; empty state retained for no-match queries.
- **BUG-012** (fake Simulate charging): superseded — control removed; Battery page shows shared percent/charging state + labeled preview usage.
- **BUG-013** (screen lock without credential flow): superseded for the selection step — choosing a type now opens a confirmation dialog (Cancel keeps current lock, OK applies + toasts). Full ChooseLock credential-entry flow remains future port work, not a regression of this entry.
- **BUG-014** (single animation scale): superseded for Settings storage — window/transition/animator scales are now separate persisted fields with separate radio groups. Host motion still consumes the animator scale (logged in FIDELITY.md).
- **BUG-015** (running services sample text): superseded — dedicated page with memory bar, per-process rows, show-cached toggle (labeled local preview data).
- **BUG-016** (homepage grouping): superseded — expressive group cards, bucket icon tiles, live summaries (capture `A1_home.png`).
- **BUG-017** (Port status row): superseded — row removed (capture `B7_about_after_scrolled_display.png`).

Still reproducing (unchanged, bug-team owned — not fixed by the port):

- **BUG-004** (airplane mode gating): audit B5 log `airplane=true, wifi stayed=true -> true, tileActive(internet)=true`. Settings UI now labels this in its footer; the state-model fix remains with the bug team.
- **BUG-010** (ringer mode effects): unchanged by design; Settings renders the real radio list bound to `ringerMode`, stream/heads-up effects remain open.

BUG-001 note: the blocking patch's encoding damage (BOM + `Â·` mojibake in `SystemUiScreen.kt`) was cleaned by the apps run on 2026-12-15 (exception (c)-style cleanup of the patch file); the functional removal of the superseded private composables is unchanged. `:hui-settings:compileKotlin :hui-systemui:compileKotlin` PASS.

## Apps-layer audit re-run — 2026-12-15 (Settings ports batch 2–3, E.2f Apps + E.2a Network)

Harness `.\gradlew.bat :hui-os:auditSettings` re-run after the E.2f/E.2a ports (new scenarios B10/B11; B1/B2 updated to the ported Internet → `Use Wi‑Fi` flow, which is port behavior, not a bug-team change):

- **BUG-004**: still reproduces — audit B5 log unchanged (`airplane=true, wifi stayed=true, tileActive(internet)=true`). Bug-team owned; the Settings network page footer now states this explicitly.
- E.2f/E.2a flows verified working in the port (not bug entries): B10 app-info/force-stop/default-apps PASS; B11 open-network connect+save, secured password dialog + Cancel, Add network dialog, mobile → APN list PASS. No new pre-existing bugs found in the replaced Apps/Network code paths (the replaced bodies were superseded wholesale by the ports).

---

## Clock Step 0 audit — 2026-12-15 (pre-port, report only)

Harness `.\gradlew.bat :hui-os:auditClock` (`hui-os/src/test/kotlin/com/hui/os/ClockAudit.kt`), captures in ignored `hui-os/build/clock-audit/`. All entries below are in the pre-existing Clock implementation (`hui-apps` `AppsState`/`AppsScreen.ClockScreen`); the port that follows this audit will supersede them page by page.

## BUG-018 — Alarm creation fails silently on invalid input (S2)
- **Area**: Clock / Alarm
- **Severity**: S2
- **Title**: Tapping the add FAB with an invalid hour/minute does nothing and shows no error
- **Repro steps**: Clock → Alarm → set Hour `25`, Minute `99` (or Hour `ab`) → tap the `+` FAB.
- **Expected**: AOSP DeskClock rejects invalid times inline and keeps the editor open with an error; the alarm is only created from the editor's confirm action.
- **Actual**: audit log `B3 invalid 25:99 FAB tap: alarms 2 -> 2, toast=null`; `B3 non-numeric 'ab' FAB tap: alarms=2, toast=null`. Fields also accept non-digits (`take(2)` only) while the Timer field filters digits.
- **Suspected cause** (hypothesis): `FloatingActionButton(onClick = { state.addAlarm() })` discards the `Boolean` result; no error state exists. `AppsScreen.kt` Alarm tab in `hui-apps`, `addAlarm()` in `AppsState.kt`.
- **Found in**: `f681e79` working tree, 2026-12-15.
- **Status**: open.

## BUG-019 — Add-alarm FAB has no accessible label (S4)
- **Area**: Clock / Alarm (accessibility)
- **Severity**: S4
- **Title**: The `+` FAB and delete icon buttons expose no content description
- **Repro steps**: Headless audit `centerOfLabel("add")` on the Alarm tab; TalkBack traversal equivalent.
- **Expected**: AOSP DeskClock FAB has a content description ("Create new alarm" class strings); every icon button is labelable/focusable by name.
- **Actual**: audit B2 `centerOfLabel("add")` found no node, so the harness could not tap the FAB at all (`alarms 2 -> 2` with default valid 7:00 entry); delete `IconButton`s likewise carry only a glyph.
- **Suspected cause** (hypothesis): `HuiSymbol("add")`/`HuiSymbol("delete")` with no `semantics { contentDescription }` on the buttons.
- **Found in**: `f681e79` working tree, 2026-12-15.
- **Status**: open.

## BUG-020 — Duplicate alarms at the same time are allowed (S3)
- **Area**: Clock / Alarm
- **Severity**: S3
- **Title**: `addAlarm()` happily creates a second enabled 07:00 alarm
- **Repro steps**: Clock → Alarm with defaults 7:00 → add; or state-level `addAlarm()` twice at 07:00.
- **Expected**: DeskClock merges/replaces or warns on identical time+days; at minimum the list cannot silently contain two enabled alarms for the same instant.
- **Actual**: audit `B7 duplicate addAlarm() result=true alarms07:00=2` (state call; UI path blocked only by BUG-019 in the harness).
- **Suspected cause** (hypothesis): no duplicate check in `AppsState.addAlarm()`.
- **Found in**: `f681e79` working tree, 2026-12-15.
- **Status**: open.

## BUG-021 — Alarm firing is notification-only: no firing screen, snooze, or dismiss (S2)
- **Area**: Clock / Alarm firing
- **Severity**: S2
- **Title**: A firing alarm only posts a notification; there is no alarm screen to snooze/dismiss it
- **Repro steps**: Fixed clock 07:00 with enabled 07:00 alarm → `updateClock()`.
- **Expected**: DeskClock launches the full-screen alarm activity (snooze/dismiss, ringing state) and a heads-up/call-style notification; spec Priority 2 requires the firing screen + heads-up behavior.
- **Actual**: audit `B4 alarm firing at 07:00: notifications=[alarm-1, message-1, calendar-1] headsUp=null` — a single BIG_TEXT notification, no alarm UI state anywhere in `AppsState`.
- **Suspected cause** (hypothesis): `checkAlarms()` only calls `notify(...)`; no ringing/snooze state machine was built.
- **Found in**: `f681e79` working tree, 2026-12-15.
- **Status**: open.

## BUG-022 — No Clock data survives an app restart (S2)
- **Area**: Clock / all tabs (persistence)
- **Severity**: S2
- **Title**: Alarms, bedtime schedule and timer state are in-memory only
- **Repro steps**: Add/modify an alarm, restart the preview (new `PhoneState`).
- **Expected**: DeskClock persists alarms (and bedtime/timer settings) across restarts; spec requires persistence across app restarts and firing while the app is closed/locked.
- **Actual**: audit `B6 fresh PhoneState alarms=[7:0, 8:30]` — session changes gone; no persistence call exists for `alarms`/`bedtimeSchedule`/`timerInput`.
- **Suspected cause** (hypothesis): `AppsState` holds everything in `mutableStateListOf` with no save/restore hook (contrast `SystemPreferences` for SystemUI state).
- **Found in**: `f681e79` working tree, 2026-12-15.
- **Status**: open.

## BUG-023 — Clock tab has no world clocks, city picker, or analog clock (S2)
- **Area**: Clock / Clock tab
- **Severity**: S2
- **Title**: The Clock tab shows only the local time text
- **Repro steps**: Clock → Clock tab (capture `A_tab_Clock.png`).
- **Expected**: DeskClock shows analog/digital local clock plus world-clock list with city picker/search.
- **Actual**: two `Text` lines (local time + hardcoded "Ho Chi Minh City · date"); no analog face, no cities.
- **Suspected cause** (hypothesis): placeholder `else` branch in `ClockScreen`.
- **Found in**: `f681e79` working tree, 2026-12-15.
- **Status**: open.

## BUG-024 — Only one timer exists; no presets or add-time (S2)
- **Area**: Clock / Timer
- **Severity**: S2
- **Title**: Timer supports a single seconds-only countdown
- **Repro steps**: Clock → Timer; try to start a second timer or use a preset chip.
- **Expected**: DeskClock supports multiple simultaneous timers, preset chips and +1 minute on a running timer.
- **Actual**: single `timerRemaining`/`timerRunning`; starting overwrites; audit B5 confirms basic expiry works (`timer` notification) but no second timer can exist. Timer finish notification id is fixed (`"timer"`), so concurrent timers could not be distinguished either.
- **Suspected cause** (hypothesis): scalar timer state in `AppsState`.
- **Found in**: `f681e79` working tree, 2026-12-15.
- **Status**: open.

## BUG-025 — First tab-chip tap is lost after opening Clock (S3)
- **Area**: Clock / navigation
- **Severity**: S3
- **Title**: The first FilterChip tap after launch does nothing; later taps work
- **Repro steps**: Open Clock (Alarm tab) → tap "Clock" chip first.
- **Expected**: Every chip tap switches tabs immediately.
- **Actual**: audit `B1 tap 'Clock' -> clockTab=Alarm`, then Timer/Stopwatch/Bedtime/Alarm taps all worked.
- **Suspected cause** (hypothesis): first tap consumed by app-launch/focus settling in the headless host, or chip row scroll/focus interaction; needs bug-team reproduction in the composed preview.
- **Found in**: `f681e79` working tree, 2026-12-15.
- **Status**: open.

## BUG-026 — Stopwatch lap API accepts laps while paused/never started (S5)
- **Area**: Clock / Stopwatch
- **Severity**: S5
- **Title**: `laps.add(...)` in UI is guarded, but the state has no guard
- **Repro steps**: State-level: fresh `AppsState` → `laps.add(stopwatchMillis)`.
- **Expected**: Laps only record while running (DeskClock semantics); the UI already disables the button correctly.
- **Actual**: audit `B7 lap added while stopwatch never started: laps=1`. UI-visible behavior is correct; severity is polish/defensive only.
- **Suspected cause** (hypothesis): direct list mutation from the screen instead of a `lap()` state function with a running check.
- **Found in**: `f681e79` working tree, 2026-12-15.
- **Status**: open.

## Apps-layer audit re-run — 2026-12-16 (E.2m System port)

- B12 scenario PASS: manual clock engages (`manualActive=true`), Date dialog opens/cancels, re-enable clears it; Reset app preferences clears the B10 force-stop (`clock forceStopped=false`); factory reset returns toast + `page=home`. No new pre-existing bugs logged for E.2m (the replaced System page body was superseded by the port).
- User-directed fidelity correction (2026-12-16): Settings statuses for pages whose structure is not yet verified against their AOSP fragment XML were downgraded from `ported` to `in progress` in PROGRESS.md; the preference-row foundation was reworked to the exact expressive frames (`styles_preference_expressive.xml` v36). Remaining per-page layout restructuring is tracked in FIDELITY.md Section E, not as bug entries (fidelity mismatches are apps-run owned).

## Apps-layer audit re-run — 2026-12-16 (Settings batch 5: Display/Sound/System XML restructure)

- New scenario B13 PASS: Screen-timeout dialog opens with exact array entries (30 seconds default), Sound page exposes persisted call/assistant/notification volumes, System → Date & time navigation works. B9 updated to the XML flow (Display → Dark theme row → Dark theme page switch) and PASSes (`page=darkTheme`, launcher/QS sync).
- Defect found by capture evidence in apps-run code and fixed same batch (exception (c), no new entry): the generic radio picker had no Cancel button, leaving the Screen-timeout dialog open over the Sound page (`B13_sound.png` first capture); Cancel added and re-verified with a clean capture.
- No new pre-existing bugs logged (all touched Settings bodies were superseded by the restructure). BUG-004/010 unchanged and still reproducing (B5 identical).

## Clock audit re-run — 2026-12-16 (Clock port superseding BUG-018…026)

Harness `.\gradlew.bat :hui-os:auditClock` re-run against the ported Clock. Dispositions (bug team owns final closure):

- **BUG-018** (silent invalid alarm): superseded — editor filters digits and shows `Enter a valid time`, stays open (B3 PASS).
- **BUG-019** (unlabeled FAB): superseded — FAB/switch/delete carry content descriptions; harness taps `Create new alarm` successfully (B2 PASS).
- **BUG-020** (duplicates): superseded — save merges identical time+days (B7 PASS: `alarms07:00=1`).
- **BUG-021** (notification-only firing): superseded — firing state + full-screen Snooze/Dismiss overlay in-app and over other surfaces (`HuiPhoneRoot` touchpoint); B4/B4b PASS, heads-up present (`headsUp=alarm-1`).
- **BUG-022** (no persistence): superseded — `ClockPreferences` round-trip restores alarms/timers/cities (B6 PASS), wired in desktop preview load/save.
- **BUG-023** (no world clocks): superseded — analog 294dp + 100dp world analogs, city picker, delete (capture `A_tab_Clock.png`).
- **BUG-024** (single timer): superseded — multi-timer list with presets/edit (B5 PASS: two timers, one expires independently).
- **BUG-025** (first tab tap lost): **not an app bug — harness artifact.** Root cause found 2026-12-16: `centerOfLabel("Clock")` resolves to the screen title text `Clock`, which precedes the chip in semantics order, in both old and new UI. Coordinate tap on the chip switches correctly (B1 PASS). Recommend bug team close as invalid; no app change was made for this entry.
- **BUG-026** (unguarded lap API): superseded — `lap()` guards on running (B7 PASS: `result=false laps=0`).

## Calculator Step 0 audit — 2026-12-16 (pre-port, report only)

Harness `.\gradlew.bat :hui-os:auditCalculator` (`hui-os/src/test/kotlin/com/hui/os/CalculatorAudit.kt`), captures in ignored `hui-os/build/calculator-audit/`. ExactCalculator has **no `android17-qpr2-release` branch** (404 on both `packages/apps/Calculator` and `packages/apps/ExactCalculator`); the port will use ExactCalculator `main` @ `8caf6b4a41d462a403c47046ff1399c758613644` as a labeled fallback (AOSP baseline, not QPR2) — see PORTING.md.

## BUG-027 — Percent after +/− is not relative to the left operand (S2)
- **Area**: Calculator / evaluator
- **Severity**: S2
- **Title**: `200+10%` and `200-10%` evaluate as absolute hundredths instead of percentages of 200
- **Repro steps**: Evaluate `200+10%` and `200-10%`.
- **Expected**: DeskClock/ExactCalculator semantics: `200+10% = 220`, `200-10% = 180` (percent-of-base for additive chains), while standalone `50% = 0.5`.
- **Actual**: audit probes `200-10% = 199.9` (and `200+10%` by the same postfix code path); `50% = 0.5` correct, `50%% = 0.005` correct.
- **Suspected cause** (hypothesis): `%` is a plain postfix `/100` in `Calculator.postfix()` with no additive-base handling.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-028 — Implicit multiplication is unsupported (S2)
- **Area**: Calculator / evaluator
- **Severity**: S2
- **Title**: `2(3+4)`, `2π`, and `2sin(0)` all error instead of multiplying
- **Repro steps**: Evaluate each expression.
- **Expected**: DeskClock supports implicit multiplication between a number/constant/closing paren and a following `(`/constant/function.
- **Actual**: audit probes all three `ERROR: Unexpected input at 2`.
- **Suspected cause** (hypothesis): parser requires explicit `*`/`/` operators between factors; no implicit-factor loop.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-029 — No degrees mode and no inverse trigonometric functions (S2)
- **Area**: Calculator / scientific pad
- **Severity**: S2
- **Title**: Trig always uses radians; there is no DEG/RAD toggle and no sin⁻¹/cos⁻¹/tan⁻¹
- **Repro steps**: Evaluate `sin(90)`; inspect the scientific pad (capture `A_portrait_scientific.png`).
- **Expected**: DeskClock scientific pad has DEG/RAD toggle and INV-provided inverse functions; `sin(90°)` in DEG mode = 1.
- **Actual**: probe `sin(90) = 0.8939966636005579` (radians); pad offers only sin/cos/tan/ln/log/sqrt/^/!/π/e/parens, no INV/DEG keys.
- **Suspected cause** (hypothesis): evaluator hardcodes radians (`Calculator` doc: "Angles are radians"); no inverse state in `CalculatorState`.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-030 — No live result preview while typing (S2)
- **Area**: Calculator / display
- **Severity**: S2
- **Title**: The result area stays empty until `=` is pressed
- **Repro steps**: Type `2+3` on the keypad (audit C1, real input).
- **Expected**: DeskClock shows a live preview result as the expression is edited.
- **Actual**: audit `C1 after 2+3 (no = yet): expression=2+3 result=''`; result only appears after `=`.
- **Suspected cause** (hypothesis): `result` is only set in the `"="` branch of `press()`.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-031 — Landscape layout is broken; scientific pad is not automatic (S3)
- **Area**: Calculator / layout
- **Severity**: S3
- **Title**: In landscape the keypad is clipped off-screen and scientific keys never appear automatically
- **Repro steps**: Open Calculator in landscape (capture `A_landscape.png`).
- **Expected**: DeskClock switches to the scientific landscape pad (full pad visible without scrolling).
- **Actual**: capture shows only the first two pad rows visible, the rest below the fold; scientific pad still requires the portrait text toggle.
- **Suspected cause** (hypothesis): `BoxWithConstraints` compact heuristic switches to a scrolling column; no orientation-based scientific layout.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-032 — Calculation history is not persisted (S3)
- **Area**: Calculator / history
- **Severity**: S3
- **Title**: History vanishes on restart
- **Repro steps**: Compute something, restart the preview, open History.
- **Expected**: DeskClock persists history across restarts.
- **Actual**: audit `C3 fresh CalculatorState history=0`; history lives only in the in-memory `mutableStateListOf`.
- **Suspected cause** (hypothesis): no persistence hook for `CalculatorState` (contrast `SystemPreferences`/`ClockPreferences`).
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-033 — No copy/paste for result or expression (S2)
- **Area**: Calculator / display
- **Severity**: S2
- **Title**: Result and expression cannot be copied to or pasted from the clipboard
- **Repro steps**: Digitize a result; look for any copy affordance (long-press, menu).
- **Expected**: DeskClock supports copy result (long-press) and paste into the expression.
- **Actual**: no clipboard code or affordance in `CalculatorScreen`/`CalculatorState` (code inspection); audit captures show no menu/copy affordance.
- **Suspected cause** (hypothesis): never implemented.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-034 — Result formatting diverges from ExactCalculator precision rules (S4)
- **Area**: Calculator / formatting
- **Severity**: S4
- **Title**: Results are formatted with a bare `%.10g`
- **Repro steps**: Evaluate `1/3`, `123456789*9`, `0.1+0.2` and compare digit counts/grouping with ExactCalculator output.
- **Expected**: ExactCalculator's formatter (significant-digit and grouping rules from its `CalculatorResult` formatting) — to be pinned from source during the port.
- **Actual**: UI shows `%.10g` output (e.g. 10 significant digits, possible exponent form for large values from the raw probe `1.111111101E9`); no grouping.
- **Suspected cause** (hypothesis): one-line `%.10g` in the `=` branch; no ported formatter.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## Calculator audit re-run — 2026-12-16 (Calculator port superseding BUG-027…034)

Harness `.\gradlew.bat :hui-os:auditCalculator` re-run against the ported Calculator (probes print observed values; changed values = superseded):

- **BUG-027** (percent-of-base): superseded — probes now `200+10% = 220.0`, `200-10% = 180.0`, standalone `50% = 0.5` preserved.
- **BUG-028** (implicit multiplication): superseded — `2(3+4) = 14.0`, `2π = 6.283…`, `2sin(0) = 0.0`. (`PhoneVerification` invalid-list expectation updated accordingly: `2(3)` moved to goldens.)
- **BUG-029** (DEG/INV): superseded — `sin(90)` in DEG = 1.0, `asin(1)` in DEG = 90.0; DEG/RAD + INV keys present and functional (C2 PASS).
- **BUG-030** (live preview): superseded — `preview=5` after typing `2+3` without `=` (C1 PASS).
- **BUG-031** (landscape): superseded — landscape renders numeric+operator+advanced side by side (capture `A_landscape.png` post-port).
- **BUG-032** (history persistence): superseded — `CalculatorPreferences` round-trip restores history+degrees (C3 PASS), wired in desktop preview.
- **BUG-033** (copy/paste): superseded — long-press result copies (with “Copied” feedback), long-press formula pastes sanitized clipboard text.
- **BUG-034** (formatting): **improved, not closed** — formatter now uses 12-significant-digit trimming (`1/3 → 0.333333333333`, large product prints plain `1111111101`); full `CalculatorResult` digit-scroll/grouping parity remains open, bug team to confirm/close at that bar.

## Phone Step 0 audit — 2026-12-16 (pre-port, report only)

Harness `.\gradlew.bat :hui-os:auditPhone` (`hui-os/src/test/kotlin/com/hui/os/PhoneAudit.kt`), captures in ignored `hui-os/build/phone-audit/`. Working behaviors confirmed: outgoing/incoming/missed flows, 30s ring timeout to Missed + notification (B4), lockscreen incoming state (B8).

## BUG-035 — No smart-dial/T9 suggestions, no Contacts tab in Dialer (S2)
- **Area**: Phone / Keypad
- **Severity**: S2
- **Title**: Typing a number never offers matching contacts/calls; Dialer has no Contacts tab
- **Repro steps**: Phone → Keypad → type digits of a known contact.
- **Expected**: AOSP Dialer smart-dial suggestions as you type; tabs are Favorites/Recents/Keypad/Contacts.
- **Actual**: audit B1 digits only fill the number field; C2-equivalent key presence checks found no suggestion UI in code or captures (`A_keypad.png`).
- **Suspected cause** (hypothesis): suggestion list never built; tab row is Favorites/Recents/Keypad only (`PhoneScreen` in `hui-apps`).
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-036 — Keypad lacks letters, long-press 0→“+”, voicemail, and DTMF (S2)
- **Area**: Phone / Keypad + InCall
- **Severity**: S2
- **Title**: Keys show digits only; `0` long-press does not insert `+`; no DTMF tones or in-call keypad
- **Repro steps**: Keypad visual inspection (capture `A_keypad.png`); in-call screen has no keypad button.
- **Expected**: AOSP dialpad keys carry ABC/DEF… subtexts, long-press 0 inserts `+`, long-press 1 calls voicemail, in-call keypad emits DTMF.
- **Actual**: separate always-visible `+` button (appends a literal `+` mid-number too, code `dialedNumber += "+"`), no long-press behaviors, no in-call keypad at all.
- **Suspected cause** (hypothesis): simplified preview pad; no combinedClickable handlers.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-037 — Recents: no grouping, no date sections, no filters, tap redials (S2/S3)
- **Area**: Phone / Recents
- **Severity**: S2
- **Title**: Call log is a flat list; tapping an entry immediately redials
- **Repro steps**: Make two calls to the same number; open Recents; tap an entry.
- **Expected**: AOSP groups by number/contact with count + expandable detail, date sections (Today/Yesterday), All/Missed filter, relative timestamps, tap opens details (call/message/copy/block/delete) instead of placing a call.
- **Actual**: `finishCall` always `add(0, ...)` (no grouping, code); rows show raw outcome strings (`Outgoing/Incoming/Missed/Declined`); row click calls `placeCall` directly (audit B6 capture `B6_recents.png`); a non-stock “Simulate incoming call” debug button sits in the Recents list.
- **Suspected cause** (hypothesis): preview list with no grouping/filter/detail layer.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-038 — In-call screen is a stub: fake Connect button, no keypad/hold/add/merge, no timer (S2)
- **Area**: Phone / InCall
- **Severity**: S2
- **Title**: Outgoing calls never connect on their own; the only transition is a non-stock “Connect preview” button
- **Repro steps**: Place a call from the keypad.
- **Expected**: AOSP InCallUI auto-transitions Calling→Connected with elapsed timer, Mute/Keypad/Speaker/Add/Hold/Merge/Swap actions, proximity-aware layout.
- **Actual**: audit B2 `PreviewCall(connected=false)` stays “Calling…” until the fake button is tapped (capture `B2_outgoing.png`); only Mute/Speaker chips exist.
- **Suspected cause** (hypothesis): preview scaffolding left in `PhoneScreen` in-call branch.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-039 — Dial-pad buttons and call/end controls lack accessible labels (S4)
- **Area**: Phone / accessibility
- **Severity**: S4
- **Title**: Digit keys, call button, backspace and end-call button expose no content descriptions
- **Repro steps**: TalkBack traversal / semantics dump on keypad and in-call screens; harness digit taps collide with any other node showing the same digit text (audit B1 landed 5 of 7 taps).
- **Expected**: AOSP dialpad keys have per-key descriptions (e.g. “5, JKL”); call/end buttons are labeled.
- **Actual**: buttons carry only visible `Text`/glyphs with no `semantics` (code), so label-based automation is ambiguous.
- **Suspected cause** (hypothesis): missing `contentDescription` on `PhoneScreen` controls.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-040 — Call history and dialed number are not persisted (S3)
- **Area**: Phone / persistence
- **Severity**: S3
- **Title**: Restarting the preview loses the entire call log
- **Repro steps**: Make calls, restart (fresh `PhoneState`).
- **Expected**: Dialer persists call history (and AOSP shows it across restarts).
- **Actual**: audit `B7 fresh PhoneState callHistory=0`.
- **Suspected cause** (hypothesis): in-memory list only, no preferences hook.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-041 — Favorites tab has no avatars/edit affordances; numbers are not formatted (S3/S4)
- **Area**: Phone / Favorites + Keypad display
- **Severity**: S3
- **Title**: Favorites are plain text rows; dialed numbers display raw without grouping/formatting
- **Repro steps**: Open Favorites (capture `A_favorites.png`); type `5550101`.
- **Expected**: AOSP favorites are photo/initial tiles; the dialpad formats numbers as you type (e.g. `(555) 010-1…` grouping rules).
- **Actual**: plain `ContactRow` list; audit B1 `dialed='50101'` raw with no formatting (harness landed 5 of 7 taps — see BUG-039).
- **Suspected cause** (hypothesis): minimal preview rows; no formatter in `CalculatorState`-adjacent phone code.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-042 — Empty-number call tap fails silently (S5)
- **Area**: Phone / Keypad
- **Severity**: S5
- **Title**: Tapping Call with no digits does nothing, with no feedback and the button looks enabled
- **Repro steps**: Keypad with empty number → tap call button.
- **Expected**: AOSP disables/hides the call action until a number exists.
- **Actual**: `placeCall()` returns false silently (audit B5 `placeCall(empty)=false`); button remains visually enabled.
- **Suspected cause** (hypothesis): no enabled-state binding on the call button.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## Apps-layer audit re-run — 2026-12-16 (batch 9: animations + Settings completeness)

- User-reported defect in apps-run code (exception (c), fixed same batch, no separate entry): data-usage sizes printed raw doubles (`36.800000000000004 MB`); `formatMb` now rounds to 1 decimal before formatting.
- B16 scenario PASS: battery/batteryUsage/batterySaverPage/about/legal/firmware/batteryInfo/wallpaperSettings/gestures/wifiPrefs/talkback/hubMode/support/supervision/personalContext/emergency/connectedDevices pages all stack-navigate and render. B15 PASS with Bluetooth turned on first (paired tap + Add-network Advanced expansion verified).
- Page transitions now use the frameworks/base activity specs (450ms `fast_out_extra_slow_in` 96dp slides, 83ms linear fades, scaled by the shared animation scale, snap when scale is 0). Toolbar collapse snap-to-edge on scroll release remains pending (scroll-linked fraction today) — fidelity item in FIDELITY.md, not a bug entry.
- Developer options per user direction are exempt from the 1:1 bar; OEM unlocking / wireless debugging / keep-screen-on / show-taps toggles added as recorded preferences.

## Contacts Step 0 audit — 2026-12-16 (pre-port, report only)

Harness `.\gradlew.bat :hui-os:auditContacts` (`hui-os/src/test/kotlin/com/hui/os/ContactsAudit.kt`), captures in ignored `hui-os/build/contacts-audit/`. Working: list tap → detail (B1), back to list (B2), name/number substring search (B3), Call linking to Phone (B4).

## BUG-043 — No create/edit/delete/share/favorite affordances (S2)
- **Area**: Contacts / list + detail
- **Severity**: S2
- **Title**: Contacts cannot be created, edited, deleted, shared, or (un)starred from Contacts itself
- **Repro steps**: Open Contacts; open a contact detail; look for Edit/Delete/Share/Favorite actions and any add-contact entry point.
- **Expected**: AOSP Contacts has a create FAB, detail-screen edit/delete/share actions and a favorite star.
- **Actual**: audit `B7 detail affordance 'Edit' present: false` (same for Delete/Share/Favorite/Create/Add). The model (`Contact`) has only id/name/number/favorite; favorite can only be toggled via Phone favorites long-press (port batch 11 code).
- **Suspected cause** (hypothesis): detail screen was built as call/message shortcuts only.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-044 — Contacts are not persisted (S3)
- **Area**: Contacts / persistence
- **Severity**: S3
- **Title**: The contact list resets to the three built-in entries on restart
- **Repro steps**: Modify favorites (or later edits), restart the preview.
- **Expected**: Contacts persist across restarts (ContactsProvider on device; preview preferences here).
- **Actual**: audit `B6 fresh contacts=[alex, sam, taylor]` regardless of session changes.
- **Suspected cause** (hypothesis): in-memory list only, no preferences hook.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-045 — List has no fast-scroll index, letter sections, or real avatars; numbers unformatted (S3/S4)
- **Area**: Contacts / list
- **Severity**: S3
- **Title**: Flat list with generic icons and raw numbers
- **Repro steps**: Open Contacts (capture `A_list.png`).
- **Expected**: AOSP list groups by letter with a fast-scroll index, contact photo/initials avatars, formatted phone numbers.
- **Actual**: flat `LazyColumn` of `ListItem`s with a generic `account_circle` glyph and raw `+1 555 0101` strings; no index rail or section headers (code + capture).
- **Suspected cause** (hypothesis): minimal preview list.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-046 — Search is substring-only with a blank empty state (S3/S4)
- **Area**: Contacts / search
- **Severity**: S3
- **Title**: No T9/smart matching; a no-match query shows a blank screen
- **Repro steps**: Search `9958` (fragment of stored numbers) and `zzzz`.
- **Expected**: Dialer/Contacts search matches T9 name sequences and number fragments, with an explicit empty-results message.
- **Actual**: audit B3 `query='9958' visible=[]` (stored numbers contain `5550102` — substring should match… see note); capture `A_search_empty.png` shows an empty list with no message. Note: the B3 expectation in the harness was wrong about substring semantics — `(name+number).contains("9958")` is false for `+1 555 0102` since the fragment spans the space (`555 0102`); the blank-state defect stands regardless.
- **Suspected cause** (hypothesis): `(name + number).contains(query)` filter with no empty-state item.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-047 — Detail screen lacks fields/actions beyond Call/Message (S3)
- **Area**: Contacts / detail
- **Severity**: S3
- **Title**: No phone-type label, email/address/notes, or secondary actions on the detail screen
- **Repro steps**: Open any contact (capture `A_detail.png`).
- **Expected**: AOSP detail shows labeled phone/email/address rows, favorite star, edit/share/delete via overflow, and call/message/video actions.
- **Actual**: generic icon + name + raw number + Call/Message tonal buttons only (code + capture).
- **Suspected cause** (hypothesis): two-field preview model.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-048 — Search field has no clear affordance or semantics (S5)
- **Area**: Contacts / search (accessibility)
- **Severity**: S5
- **Title**: The search box cannot be cleared except by deleting text; no content description
- **Repro steps**: Type a query; look for a clear (×) button.
- **Expected**: AOSP search bar has a clear button and hint semantics.
- **Actual**: plain `OutlinedTextField(label="Search contacts")` with no trailing clear action (code).
- **Suspected cause** (hypothesis): minimal field wiring.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## Contacts audit re-run — 2026-12-16 (Contacts port superseding BUG-043…048)

Harness `.\gradlew.bat :hui-os:auditContacts` re-run against the ported Contacts (pinned AOSP Contacts `820a8a55…`). Dispositions (bug team owns final closure):

- **BUG-043** (no create/edit/delete/share/favorite): superseded — list FAB `Create new contact` (B9 tap opens editor, valid save adds + selects, invalid save keeps editor open with `Error saving contact`); detail Edit/Share/Delete + favorite toggle (B7 all present, B8 `Remove from favorites` tap works).
- **BUG-044** (no persistence): superseded — `ContactsPreferences` round-trip (B6 `taylor:fav=true` restored into fresh state), wired in desktop preview (`local-data/contacts.properties`).
- **BUG-045** (flat list): superseded — letter sections + fast-scroll rail, 40dp initials avatars, formatted numbers (capture `A_list.png`).
- **BUG-046** (substring-only search, blank empty state): superseded — `searchContacts` matches digit fragments across groups (B3 `5501` → all three) and T9 (`726` → Sam Rivera); explicit `No contacts` empty state (capture `A_search_empty.png`). Query `9958` legitimately matches nothing (no stored number contains it).
- **BUG-047** (detail lacks fields/actions): superseded — Phone/Email/Address/Notes cards, Call/Message/Video chat/Email actions, Edit/Share/Delete/favorite (capture `B7_detail_ported.png`).
- **BUG-048** (no clear-search affordance): superseded — trailing clear button with `Clear search` semantics (B11 present; capture `A_search_empty.png`).

## Messages Step 0 audit — 2026-12-16 (pre-port, report only)

Harness `.\gradlew.bat :hui-os:auditMessages` (`hui-os/src/test/kotlin/com/hui/os/MessagesAudit.kt`), captures in ignored `hui-os/build/messages-audit/`. Working: list tap → thread (B1), back (B2), search filter incl. attachment titles (B3), send (B4), blank-send rejection (B5), receive + notification (B6), composeTo reuse/create (B7), reaction toggle (B8), attachment-only send (B9).

## BUG-049 — No conversation management actions anywhere (S2)
- **Area**: Messages / list + thread
- **Severity**: S2
- **Title**: Archive, mute, block, delete, mark-unread, details and in-thread call do not exist
- **Repro steps**: Open Messages; open a thread; look for an overflow/details menu and any list long-press actions.
- **Expected**: AOSP/Pixel Messages conversations can be archived, muted, blocked, deleted, marked unread; the thread header offers Details and Call.
- **Actual**: audit B11 — every probed affordance (`Details`, `Call`, `Archive`, `Mute`, `Block`, `Delete`, `More options`, `Mark as unread`) present: false, on both thread and list. No overflow menu exists in code.
- **Suspected cause** (hypothesis): management layer never built (`MessagesScreen` in `hui-apps`).
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-050 — Non-stock "Simulate incoming message" debug button inside the thread (S2)
- **Area**: Messages / thread
- **Severity**: S2
- **Title**: A preview-only debug control sits in the stock conversation surface
- **Repro steps**: Open any conversation (capture `A_thread.png`).
- **Expected**: stock thread surfaces only (messages, composer); incoming messages arrive from the messaging service.
- **Actual**: a visible `Simulate incoming message` button above the composer calls `receiveMessage(...)` directly (code `AppsScreen.kt` thread branch; capture `A_thread.png`).
- **Suspected cause** (hypothesis): preview scaffolding left in the page body (same class as old BUG-012).
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-051 — Conversations are not persisted (S3)
- **Area**: Messages / persistence
- **Severity**: S3
- **Title**: All threads, messages and reactions vanish on restart
- **Repro steps**: Send/react/create threads, restart the preview.
- **Expected**: Messages persist across restarts (telephony provider on device; preview preferences here).
- **Actual**: audit `B10 fresh conversations=[alex:3, sam:1]` regardless of session edits.
- **Suspected cause** (hypothesis): in-memory lists only, no preferences hook (contrast Clock/Calculator/CallLog/Contacts preferences).
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-052 — Compose is a single free-text recipient field (S2)
- **Area**: Messages / new conversation
- **Severity**: S2
- **Title**: No contact suggestions, no contact picker, no group recipients
- **Repro steps**: Messages → compose icon (capture `A_compose.png`).
- **Expected**: AOSP/Pixel compose offers contact search-as-you-type with suggestions and multi-recipient group creation.
- **Actual**: one `OutlinedTextField` ("Name or number") + `Start chat`; a name only resolves by exact contact-name equality in `composeTo`, otherwise a raw thread id is created. No suggestions list exists.
- **Suspected cause** (hypothesis): minimal recipient wiring.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-053 — Conversation list lacks timestamps/unread state and does not reorder on send (S3)
- **Area**: Messages / list
- **Severity**: S3
- **Title**: Flat rows with generic icons; newest activity does not surface to the top
- **Repro steps**: Send a message in the older thread (audit B4/B12); inspect rows (capture `A_list.png`).
- **Expected**: rows show contact avatar/initials, last-message time and unread emphasis; sending/receiving moves the thread to the top.
- **Actual**: audit B4 `order=[alex, sam]` after sending in Sam's thread; B12 order unchanged after another send. Rows use a generic `account_circle` glyph with no time or unread indicator.
- **Suspected cause** (hypothesis): list renders insertion order; no timestamp/unread fields in the model.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-054 — Thread bubbles carry non-stock chrome; header is plain text (S4)
- **Area**: Messages / thread
- **Severity**: S4
- **Title**: Every bubble shows an inline timestamp and a literal "React" text button
- **Repro steps**: Open a thread (capture `A_thread.png`).
- **Expected**: Stock bubbles show text (and a reaction badge when set); timestamps appear in date separators / on selection, reactions via long-press or hover action; the header shows avatar + name with call/details affordances.
- **Actual**: each bubble embeds `time` text and a `React` `TextButton` (visible literal "React" on every message); header is a bare name `Text` with no avatar or actions.
- **Suspected cause** (hypothesis): simplified bubble layout.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-055 — Composer and search polish gaps (S5)
- **Area**: Messages / composer + search (accessibility)
- **Severity**: S5
- **Title**: No emoji/camera/voice attach affordances; search field has no clear button or semantics
- **Repro steps**: Open a thread (capture `A_thread.png`); type a search query.
- **Expected**: composer offers emoji, attach (photo/camera) and voice entry points with labeled buttons; search supports one-tap clear.
- **Actual**: only a photo-attach menu (`Attach preview photo` semantics, preview gallery items) exists; no emoji/voice/camera controls; `OutlinedTextField(label="Search messages")` has no trailing clear action and no content description (code).
- **Suspected cause** (hypothesis): minimal composer/search wiring.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## Messages audit re-run — 2026-12-16 (Messages port superseding BUG-049…055)

Harness `.\gradlew.bat :hui-os:auditMessages` re-run against the ported Messages (pinned AOSP Messaging `82e83d0e…`). Dispositions (bug team owns final closure):

- **BUG-049** (no management actions): superseded — thread overflow (Details/Archive/Turn off notifications/Block/Delete, B11 all present via real tap) + list long-press menu; Details screen (`People & options`); state machine B13 (mute/archive/unarchive/block/unblock/delete+Undo/mark-unread all verified).
- **BUG-050** ("Simulate incoming message" debug button): superseded — removed; B11 probe `present: false` on the ported thread.
- **BUG-051** (no persistence): superseded — `MessagesPreferences` round-trip (B10 restored `sam:4, thread-10:0, alex:3`), wired in desktop preview (`local-data/messages.properties`).
- **BUG-052** (free-text compose): superseded — recipient search-as-you-type over contacts (B14 `ta` → Taylor Chen), staged-recipient chips, single-recipient reuse and multi-recipient group threads (`Alex Morgan, Sam Rivera`).
- **BUG-053** (list ordering/identities): superseded — newest activity moves to top (B4 `order=[sam, alex]`, B12), 56dp initials avatars, timestamps, unread bold + dot, muted bell, attachment preview (capture `A_list.png`).
- **BUG-054** (bubble chrome/header): superseded — header avatar + number + Make-a-call + overflow; bubbles 16sp with 12sp metadata underneath and a reaction badge; long-press reaction picker (B8 toggle still verified) (capture `B11_thread_ported.png`).
- **BUG-055** (composer/search polish): superseded — clear-search button, `Add an attachment` semantics, functional emoji row (B15 draft gains the emoji), `Send Message` semantics (AOSP `sendButtonContentDescription`).

Harness note: B11 initially failed to open the overflow because the B6 heads-up banner covered the thread header in headless captures; harness now clears notifications first (app behavior correct — the banner auto-dismisses on device).

## Files Step 0 audit — 2026-12-16 (pre-port, report only)

Harness `.\gradlew.bat :hui-os:auditFiles` (`hui-os/src/test/kotlin/com/hui/os/FilesAudit.kt`), captures in ignored `hui-os/build/files-audit/`. Working: row tap sets `selectedFile` (B1), back clears it (B2).

## BUG-056 — Browse surface is four static rows; no roots, search, sort, or view toggle (S2)
- **Area**: Files / browse
- **Severity**: S2
- **Title**: No DocumentsUI browse structure (roots drawer, search, sort, grid/list) exists
- **Repro steps**: Open Files (capture `A_browse.png`); look for search, sort, view-mode and overflow controls.
- **Expected**: DocumentsUI/Files has a root list (Recent/Images/Audio/Videos/Documents/Downloads), a search field, sort-by, grid/list toggle and overflow (New folder etc.).
- **Actual**: audit B4 — `Search`, `Sort by`, `Grid view`, `List view`, `New folder`, `Recent`, `Starred` all present: false. The body is a hardcoded 4-entry list; tapping `Downloads` merely sets `selectedFile="Downloads"` (B1).
- **Suspected cause** (hypothesis): placeholder browse list (`FilesScreen` in `hui-apps`).
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-057 — Tapping "Documents" jumps straight to a single hardcoded sample file (S2)
- **Area**: Files / browse
- **Severity**: S2
- **Title**: Folder rows do not open folders; Documents hardcodes `Notes.txt`
- **Repro steps**: Files → tap Documents (code path).
- **Expected**: Opens the Documents folder listing its files.
- **Actual**: click handler is `selectedFile = if (name == "Documents") "Notes.txt" else name` — no folder model exists; other rows select their own row name as a pseudo-file (B1).
- **Suspected cause** (hypothesis): no file/folder model behind the rows.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-058 — File "detail" is a placeholder text page with no metadata or actions (S2)
- **Area**: Files / detail
- **Severity**: S2
- **Title**: Opening a file shows only its name and a preview disclaimer
- **Repro steps**: Open any row (capture `A_detail.png`).
- **Expected**: DocumentsUI shows file details (type, size, modified date, path) and actions (open, share, rename, delete, details).
- **Actual**: `Text(file)` + a fixed sample-document disclaimer paragraph; no metadata fields and no action controls in code.
- **Suspected cause** (hypothesis): detail branch never built.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-059 — No file operations exist (S2)
- **Area**: Files / operations
- **Severity**: S2
- **Title**: Create/rename/delete/star/select/copy/move are all absent
- **Repro steps**: Look for any file operation affordance on browse and detail surfaces.
- **Expected**: DocumentsUI supports new folder, rename, delete (trash), star, multi-select with move/copy/share actions.
- **Actual**: no such controls or state in code (`selectedFile: String?` is the entire model); audit B4 probes all false.
- **Suspected cause** (hypothesis): operations layer never built.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-060 — Files state has no model or persistence (S3)
- **Area**: Files / state
- **Severity**: S3
- **Title**: The only Files state is a session-only `selectedFile` string
- **Repro steps**: Restart the preview; inspect `AppsState` Files fields.
- **Expected**: A real file list (name/type/size/date/starred/trashed) persisted across restarts (DocumentsProvider on device; preview preferences here).
- **Actual**: audit B5 fresh `selectedFile=null`; no file collection exists in `AppsState` at all.
- **Suspected cause** (hypothesis): preview stub.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-061 — Preview-data labels are rendered inside the stock surface (S4)
- **Area**: Files / browse + detail
- **Severity**: S4
- **Title**: "2 sample files", "preview images" and a sample-document disclaimer appear as stock UI text
- **Repro steps**: Open Files and any file (captures `A_browse.png`, `A_detail.png`).
- **Expected**: Stock Files chrome only; preview data, if any, is labeled in fidelity docs, not in the emulated surface (same class as BUG-012/050).
- **Actual**: row subtitles read `2 sample files` / `${photos.size} preview images` / `No audio files`, and the detail page is the disclaimer paragraph itself.
- **Suspected cause** (hypothesis): preview scaffolding text left as row content.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## Files audit re-run — 2026-12-16 (Files port superseding BUG-056…061)

Harness `.\gradlew.bat :hui-os:auditFiles` re-run against the ported Files (pinned DocumentsUI `0c5d8d6f…`). Dispositions (bug team owns final closure):

- **BUG-056** (static browse): superseded — roots chips (Recent/Images/Audio/Videos/Documents/Downloads/Trash), search field with clear, sort dialog, grid/list toggle, overflow (B4/B12 probes pass; captures `A_browse.png`).
- **BUG-057** (Documents hardcodes Notes.txt): superseded — real folder model; Documents root lists its entries, `Trips` subfolder drills in (B11), row tap opens the detail page by entry id.
- **BUG-058** (placeholder detail): superseded — detail/info page with Open/Share/star/Rename/Delete and Type/Size/Modified/Location/MIME rows (capture `A_detail.png`).
- **BUG-059** (no operations): superseded — new folder, rename (validated), select-all/long-press multi-select, move-to-trash, restore, delete-forever, empty-trash, star toggle (B10 state checks + B12 overflow items).
- **BUG-060** (no model/persistence): superseded — `FileEntry` model (14 seeded entries) + `FilesPreferences` round-trip wiring (`local-data/files.properties`); B5 fresh state carries the list.
- **BUG-061** (preview labels in stock surface): superseded — stock labels only (`No items`, root names, dates/sizes); no sample/preview wording remains in Files UI.

## Photos Step 0 audit — 2026-12-16 (pre-port, report only)

Harness `.\gradlew.bat :hui-os:auditPhotos` (`hui-os/src/test/kotlin/com/hui/os/PhotosAudit.kt`), captures in ignored `hui-os/build/photos-audit/`. Working: grid tap → viewer (B1), back (B2), camera capture lands in library (B4).

## BUG-062 — Grid has no search, sections, or library modes (S2)
- **Area**: Photos / grid
- **Severity**: S2
- **Title**: Flat 2-column titled tiles; no search, date sections, Favorites or Trash
- **Repro steps**: Open Photos (capture `A_grid.png`); look for search and mode tabs.
- **Expected**: Gallery/Photos grid is organized by date with search and library modes (Photos/Favorites/Trash).
- **Actual**: audit B5 grid probes (`Search`, `Favorites`, `Trash`) all present: false. Grid is a fixed 2-column list of scene tiles with text titles under each tile.
- **Suspected cause** (hypothesis): minimal preview grid (`PhotosScreen` in `hui-apps`).
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-063 — Viewer has no share/favorite/info/edit actions or paging (S2)
- **Area**: Photos / viewer
- **Severity**: S2
- **Title**: The photo viewer offers only a title and a delete button
- **Repro steps**: Open any photo (capture `A_detail.png`); audit B5 viewer probes.
- **Expected**: Viewer offers Share, favorite, Details/info, Delete and previous/next navigation.
- **Actual**: audit B5 viewer probes (`Share`, `Edit`, `Delete`, `Details`, `Favorite`, `Previous`, `Next`) all present: false — the only visible control is the preview-labeled delete below the title (code).
- **Suspected cause** (hypothesis): viewer body never built beyond scene + title.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-064 — Delete is permanent and immediate: no trash, confirm, or undo (S2)
- **Area**: Photos / viewer
- **Severity**: S2
- **Title**: Tapping delete destroys the photo instantly with no recovery path
- **Repro steps**: Open a photo → tap the delete button (audit B3: `photos=[2, 3]` immediately).
- **Expected**: Gallery/Photos moves deletions to Trash (with Undo) or confirms first; recovery is possible.
- **Actual**: `state.photos.remove(selected)` runs on tap — no confirmation dialog, no trash state, no undo (code + B3).
- **Suspected cause** (hypothesis): direct list removal in the viewer button handler.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-065 — Photos are not persisted (S3)
- **Area**: Photos / persistence
- **Severity**: S3
- **Title**: Captures and deletions vanish on restart
- **Repro steps**: Capture/delete photos, restart the preview.
- **Expected**: Library changes persist across restarts (MediaStore on device; preview preferences here).
- **Actual**: audit `B6 fresh photos=[1, 2, 3]` regardless of session captures/deletes.
- **Suspected cause** (hypothesis): in-memory list only, no preferences hook.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-066 — Grid tiles overflow their cells and titles sit on the artwork (S4)
- **Area**: Photos / grid rendering
- **Severity**: S4
- **Title**: Preview scenes draw outside their grid cells
- **Repro steps**: Open Photos (capture `A_grid.png`).
- **Expected**: Tiles are clipped to their cells; titles (if shown) do not overlap artwork.
- **Actual**: capture shows scene hills spilling across neighboring cells and title text rendered over the art; tiles use a fixed 180dp height regardless of cell.
- **Suspected cause** (hypothesis): `PreviewScene` drawn unclipped at intrinsic height in a `Column` cell.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-067 — Preview-only labels inside the stock surface (S4)
- **Area**: Photos / grid + viewer
- **Severity**: S4
- **Title**: "Delete from preview gallery" and "Preview photo N" appear as stock UI text
- **Repro steps**: Open a photo; capture a photo from Camera and read its title.
- **Expected**: Stock Photos chrome only (same class as BUG-012/050/061).
- **Actual**: viewer button reads `Delete from preview gallery`; `takePhoto()` titles captures `Preview photo ${n}` (audit B4 `first=Preview photo 3`).
- **Suspected cause** (hypothesis): preview scaffolding strings left in place.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## Photos audit re-run — 2026-12-16 (Photos port superseding BUG-062…067)

Harness `.\gradlew.bat :hui-os:auditPhotos` re-run against the ported Photos (pinned Gallery2 `400993d8…`). Dispositions (bug team owns final closure):

- **BUG-062** (flat grid): superseded — month-sectioned 3-column square-tile grid with search and Photos/Favorites/Trash modes (B7 sections, B10 grid probes; capture `A_grid.png`).
- **BUG-063** (bare viewer): superseded — bottom action bar (Share/favorite/Details/Delete), previous/next paging, details dialog (B10 viewer probes all present; capture `A_detail.png`).
- **BUG-064** (permanent immediate delete): superseded — delete moves to Trash with confirmation + Undo; Trash mode restores or deletes forever (B9 trash/undo/restore state checks).
- **BUG-065** (no persistence): superseded — `PhotosPreferences` round-trip incl. favorite flag (B8 restored=true), wired in desktop preview (`local-data/photos.properties`).
- **BUG-066** (tiles overflow cells): superseded — cells are clipped squares (`aspectRatio(1f)` + clip); capture `A_grid.png` shows contained tiles, no spill.
- **BUG-067** (preview labels): superseded — stock labels only (`Delete`, `Details`, `Share`); camera captures are titled `IMG_####.jpg` (B4 `first=IMG_0010.jpg`).

## Camera Step 0 audit — 2026-12-16 (pre-port, report only)

Harness `.\gradlew.bat :hui-os:auditCamera` (`hui-os/src/test/kotlin/com/hui/os/CameraAudit.kt`), captures in ignored `hui-os/build/camera-audit/`. Working: shutter capture (B1), mode switch + video record toggle (B2), timer countdown arm/cancel/fire (B3).

## BUG-068 — Capture modes are Photo/Video/Portrait only; no HDR/Night/Panorama (S2)
- **Area**: Camera / modes
- **Severity**: S2
- **Title**: Stock capture modes (HDR, Night Sight, Panorama, Slow-mo, Timelapse) do not exist
- **Repro steps**: Open Camera; inspect the mode row and audit B5 probes.
- **Expected**: Pixel/AOSP Camera offers Photo/Night Sight/Portrait/Video/Panorama modes with HDR control.
- **Actual**: audit B5 — `HDR`, `Night`, `Panorama` present: false. Mode row is `Photo/Video/Portrait` text buttons; Portrait runs the identical capture path as Photo (code `selectCameraMode` only sets the label string).
- **Suspected cause** (hypothesis): mode model never built beyond a label.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-069 — Top-bar controls have no accessible labels (S4)
- **Area**: Camera / accessibility
- **Severity**: S4
- **Title**: Flash and camera-switch buttons expose no content descriptions
- **Repro steps**: TalkBack/semantics traversal of the camera surface; audit B5.
- **Expected**: Every camera control is labeled (e.g. "Flash on/off", "Switch camera").
- **Actual**: audit B5 `Switch camera present: false`; flash and both switch buttons carry only glyphs (code: no `semantics` on those `IconButton`s). Only the tune button (`Camera options`) and shutter are labeled.
- **Suspected cause** (hypothesis): missing `contentDescription` wiring.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-070 — Settings live in a cycling dropdown menu (S3)
- **Area**: Camera / options
- **Severity**: S3
- **Title**: Timer/Aspect/Grid cycle values on tap inside a dropdown instead of a settings surface
- **Repro steps**: Camera → tune (`Camera options`) menu → tap Timer/Aspect ratio repeatedly.
- **Expected**: Camera2/Pixel settings surface with explicit value choices (timer off/3s/10s, aspect ratios, grid lines) that stay selected and labeled.
- **Actual**: each menu item cycles its value on tap (`0 -> 3 -> 10`, `4:3 -> 16:9 -> 1:1`) with the menu as the only editor; no settings page, no persistent selected-state affordance beyond the item's inline suffix text (code, `CameraScreen` options menu).
- **Suspected cause** (hypothesis): dropdown used as a shortcut instead of a settings model.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-071 — Camera settings are not persisted (S3)
- **Area**: Camera / persistence
- **Severity**: S3
- **Title**: Mode/zoom/flash/ratio/grid/timer reset on every restart
- **Repro steps**: Change settings, restart the preview.
- **Expected**: Camera2 persists capture settings across restarts.
- **Actual**: audit `B6 fresh: mode=Photo zoom=1.0 flash=false ratio=4:3 front=false grid=false timer=0` regardless of session changes; no preferences hook exists.
- **Suspected cause** (hypothesis): in-memory state only.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-072 — Duplicate switch-camera buttons (S4)
- **Area**: Camera / controls layout
- **Severity**: S4
- **Title**: Two unlabeled buttons both toggle the front camera
- **Repro steps**: Open Camera (capture `A_camera.png`): top-right `flip_camera_android` and bottom-right `cameraswitch` both flip `cameraFront` (code).
- **Expected**: One labeled switch-camera control.
- **Actual**: two glyph-only buttons perform the identical toggle (lines in `CameraScreen` top row and shutter row).
- **Suspected cause** (hypothesis): preview scaffolding duplicated the control during layout iterations.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## BUG-073 — Video recording has no timecode or distinct recording UI (S3)
- **Area**: Camera / video
- **Severity**: S3
- **Title**: Recording is a flag behind a "Video preview" caption
- **Repro steps**: Switch to Video, tap shutter (audit B2 `recording=true`), inspect surface (capture `A_recording.png`).
- **Expected**: Recording shows elapsed timecode, a recording indicator and stop affordance; ending saves a video.
- **Actual**: the viewfinder shows only the text `Video preview`; no elapsed timer exists (no recording-start timestamp in state), and stopping discards the take without producing any library entry (code `pressShutter`/`takePhoto` Video branch).
- **Suspected cause** (hypothesis): recording modeled as a boolean toggle only.
- **Found in**: `f681e79` working tree, 2026-12-16.
- **Status**: open.

## Camera audit re-run — 2026-12-16 (Camera port superseding BUG-068…073)

Harness `.\gradlew.bat :hui-os:auditCamera` re-run against the ported Camera (pinned Camera2 `4992f066…`). Dispositions (bug team owns final closure):

- **BUG-068** (modes): superseded — mode row now Photo/Portrait/Night Sight/Panorama/Video/Slow Motion/Timelapse with distinct still vs recording capture paths; HDR toggle button + settings switch (B5/B9 `HDR present: true`).
- **BUG-069** (unlabeled controls): superseded — Flash, HDR, Switch camera, Gallery, zoom chips and settings rows all carry content descriptions (B9 probes all true).
- **BUG-070** (cycling dropdown settings): superseded — dedicated Camera settings page (`pref_camera_settings_category`) with explicit choice dialogs for Countdown timer/Aspect ratio/Grid/Flash mode and HDR/Night Sight switches (capture `B9_options_menu.png`).
- **BUG-071** (no persistence): superseded — `CameraPreferences` round-trips mode/zoom/flash-mode/HDR/front/ratio/grid/timer (B7/B8 restored values), wired in desktop preview (`local-data/camera.properties`).
- **BUG-072** (duplicate switch buttons): superseded — single labeled `Switch camera` control in the shutter row; top row is Flash/HDR/options.
- **BUG-073** (no recording timecode): superseded — recording shows elapsed timecode (`recordingElapsedMillis` via tick) with stop affordance; stopping saves a `VID_####.mp4` library entry (B2 shutter toggles verified).

## Shade/QS Step 0 audit — 2026-12-16 (expanded-scope surface, report first)

Reference: API 36 emulator shade capture (`scratch/ref-captures/ref36_shade.png`, center-pull combined QS+notifications). Ours: `hui-os/build/verify-screens/D01_quick_settings.png`, `D02_notifications.png`. Previously out-of-scope (consumed as-is); brought into scope by owner directive 2026-12-16. Fixes below are fidelity work (apps-run owned per scope override), except pure state-model defects which stay bug-team owned.

## BUG-074 — QS tiles render icons inside circles; no dual-target chevrons (S4)
- **Area**: SystemUI / Quick Settings tiles
- **Severity**: S4
- **Title**: Tile icons sit in filled circles; reference tiles are bare icon + label/subtitle + chevron
- **Repro steps**: Open QS expanded (capture `D01_quick_settings.png`) vs reference shade capture.
- **Expected**: Tiles show bare icon at left, title + subtitle, and a chevron on dual-target tiles (Internet/Bluetooth/Modes/Device controls/Wallet).
- **Actual**: every tile icon is drawn inside a white/colored circle chip; no chevrons anywhere (capture D01).
- **Suspected cause** (hypothesis): tile anatomy from an earlier tile spec iteration (`QuickSettingTile` in `hui-systemui`).
- **Found in**: working tree, 2026-12-16.
- **Status**: open. Superseded by batch-19 tile fix (see below) pending bug-team confirmation.

## BUG-075 — Invented "Preview network" footer text in QS (S4)
- **Area**: SystemUI / QS footer
- **Severity**: S4
- **Title**: Non-stock footer label sits where reference has only edit/settings/power affordances
- **Repro steps**: Open expanded QS (capture `D01_quick_settings.png`, bottom-left).
- **Expected**: Stock footer only (edit, settings, power icons); no carrier/preview text on the left in expanded QS.
- **Actual**: literal `Preview network` text at bottom-left (same class as BUG-061/067).
- **Suspected cause** (hypothesis): preview scaffolding label.
- **Found in**: working tree, 2026-12-16.
- **Status**: open. Superseded by batch-19 fix (footer text removed).

## BUG-076 — Notification grouping/count badges absent (S3)
- **Area**: SystemUI / shade notifications
- **Severity**: S3
- **Title**: Cards are ungrouped singles; reference groups by app with count badges + Silent section
- **Repro steps**: Post 2+ notifications from one app; open shade (reference capture `ref36_shade.png` vs ours `D02_notifications.png`).
- **Expected**: Alerts grouped per app with a count badge, Conversations first, Silent section below, Manage/Clear all pills.
- **Actual**: ours sections by Conversations/Notifications with ungrouped icon-glyph cards and text-style Manage/Quick Settings footer.
- **Suspected cause** (hypothesis): grouping model from earlier SystemUI port lags the reference templates.
- **Found in**: working tree, 2026-12-16.
- **Status**: open (rework in progress under expanded scope).

## Launcher Step 0 audit — 2026-12-16 (expanded-scope surface, report first)

Reference: API 36 emulator home + All Apps captures (`scratch/ref-captures/ref36_launcher.png`, `ref36_allapps.png`). Ours: `hui-os/build/verify-screens/B01_home_pixel10.png`, `B15_all_apps_work.png`. Previously out-of-scope (consumed as-is); in scope per owner directive 2026-12-16.

## BUG-077 — App icons are monochrome glyph tiles, not adaptive icons (S3)
- **Area**: Launcher / home + All Apps icons
- **Severity**: S3
- **Title**: Reference shows real adaptive app icons; ours are symbol glyphs in circles
- **Repro steps**: Compare ref36_launcher/ref36_allapps with B01/B15 captures.
- **Expected**: Stock adaptive icons per app (foreground/background layers, themed masking).
- **Actual**: every app renders a Material-symbol glyph in a tinted circle (e.g. Mail envelope, Photos glyph) — no per-app adaptive artwork exists in the catalog.
- **Suspected cause** (hypothesis): icon artwork layer deferred since §B2.6; catalog carries symbols only (`LauncherApps` in `hui-launcher`).
- **Found in**: working tree, 2026-12-16.
- **Status**: open (known deferred item; pixel diffs dominated by this).

## BUG-078 — Default hotseat composition/order differs (S4)
- **Area**: Launcher / hotseat
- **Severity**: S4
- **Title**: Ours seats Phone/Messages/Maps/Browser/Camera; reference seats Phone/Messages/Chrome/Gmail
- **Repro steps**: Reference home capture hotseat row vs B01 capture.
- **Expected**: Phone, Messages, Chrome, Gmail (emulator/Pixel default workspace).
- **Actual**: `LauncherApps.dock = [phone, messages, maps, browser, camera]` (4-icon grids filtered Maps → Phone/Messages/Browser/Camera).
- **Suspected cause** (hypothesis): default workspace authored before reference capture existed.
- **Found in**: working tree, 2026-12-16.
- **Status**: open. Superseded by batch-21 fix (dock reordered to phone/messages/browser/mail/camera) pending bug-team confirmation. Batch 42: count verified pinned (`numHotseatIcons=5` in bundled `device_profiles.xml` 5_by_5); composition retained as Pixel override per AGENTS §2.2 (pinned AOSP hotseat slot 2 is Maps/Music — see FIDELITY batch 42).

## BUG-079 — QSB icons are monochrome glyphs (S4)
- **Area**: Launcher / Quick Search Box
- **Severity**: S4
- **Title**: Search pill shows magnifier/mic/scan glyphs; reference shows multicolor G, microphone and Lens icons
- **Repro steps**: Compare QSB in B01 capture vs ref36_launcher/ref36_allapps.
- **Expected**: Stock QSB with Google “G”, microphone and Lens pictograms.
- **Actual**: magnifier at left, monochrome mic/scan at right.
- **Suspected cause** (hypothesis): glyph-only icon set; multicolor brand pictograms not drawn.
- **Found in**: working tree, 2026-12-16.
- **Status**: open — decided batch 37 (2026-12-16): multicolor G/mic/Lens are proprietary Google pictograms (never committed per AGENTS.md §2) and hand-drawn logo approximations would be guessed artwork (token discipline forbids); glyphs retained until the BUG-077 original-artwork layer exists. Not a fix; remains deferred with BUG-077.

## BUG-080 — Home workspace content/wallpaper differ from reference default (S4)
- **Area**: Launcher / workspace
- **Severity**: S4
- **Title**: Procedural light wallpaper + Google folder/Mail/Photos/Settings row vs reference dark default workspace
- **Repro steps**: Compare B01 capture with ref36_launcher (heads-up covers At a Glance there).
- **Expected**: Stock Pixel default workspace (dark wallpaper, sparse default icons, At a Glance at top).
- **Actual**: light procedural hills wallpaper; populated first page with Google folder and Mail/Photos/Settings icons.
- **Suspected cause** (hypothesis): preview workspace fixtures authored without a reference default-workspace definition (Pixel default layout XML is proprietary and not committed per repo rules).
- **Found in**: working tree, 2026-12-16.
- **Status**: open.

## Apps-layer audit re-run — 2026-12-16 (batch 10: toolbar snap, developer restructure, search page, app-info order)

- B15/B16 PASS with the restructured pages (Bluetooth dialog flows, Add-network Advanced expansion, battery/about/gestures/wifiPrefs/talkback/hub/support/supervision/personalContext/emergency/connectedDevices stack navigation). B8 build-number sequence now drives remaining taps through the same `tapBuild()` controller after one real row tap (headless drag-scrolling of the long About list did not reliably reach the row; noted in harness comments).
- No new pre-existing bugs logged (all touched Settings bodies superseded by restructures). BUG-004/010 unchanged.

## Apps-layer audit re-run — 2026-12-16 (Settings batch 6: Notifications/Accessibility/Security/Privacy/Location XML restructure)

- New scenario B14 PASS: Notifications → App notifications → Messages app-notifications page (`channels=[Chat messages, Other notifications]`), Accessibility/Privacy/Modes pages render via A3 captures (now including privacy/modes/safety). Harness lesson logged in-code: off-screen row taps can hit the gesture pill and exit to Home (two B14 captures initially showed the launcher), so below-fold rows are stack-navigated in the harness.
- No new pre-existing bugs logged (touched bodies superseded by the restructure; the B14 capture issue was an apps-run harness defect, fixed same batch). BUG-004/010 still reproduce (B5 identical).

## Settings Apps-dashboard audit — 2026-12-16 (batch 38: Contacts storage / Unused apps / App battery usage)

## BUG-081 — Contacts storage dashboard row/page missing (S4)
- **Area**: Settings / Apps dashboard
- **Title**: Pinned `apps.xml` has a Contacts storage preference (order 13) opening `ContactsStorageSettings` (account-selection: intro message + "Where to save contacts" radios); ours has no row and no page.
- **Status**: open at audit; ported in batch 38 (own-code Step-0).

## BUG-082 — Unused apps dashboard row/page missing (S4)
- **Area**: Settings / Apps dashboard
- **Title**: Pinned `apps.xml` has Unused apps (order 15, `ACTION_MANAGE_UNUSED_APPS` → hibernation manage list, summary "{count} unused apps"); ours has no row/page. Per-app hibernation toggles exist in App info.
- **Status**: open at audit; ported in batch 38 (own-code Step-0).

## BUG-083 — App battery usage dashboard row/page missing (S4)
- **Area**: Settings / Apps dashboard
- **Title**: Pinned `apps.xml` has App battery usage (order 17, summary "Set battery usage for apps", ManageApplications battery-usage list); ours has no row/page (`batteryUsage` page is the Battery breakdown, a different surface).
- **Status**: open at audit; ported in batch 38 (own-code Step-0).

## BUG-084 — Cloned Apps dashboard row/page missing (S4)
- **Area**: Settings / Apps dashboard
- **Title**: Pinned `apps.xml` has Cloned Apps (order -995, summary "%1$s cloned, %2$d available to clone", ManageApplications cloned list); ours omitted it (batch 36) for lack of a clone surface/state.
- **Status**: open at audit; ported in batch 40 (own-code Step-0).

## BUG-085 — Aspect ratio / Advanced dashboard section missing (S4)
- **Area**: Settings / Apps dashboard
- **Title**: Pinned `apps.xml` has an "Advanced" category with Aspect ratio (order 22, summary `aspect_ratio_summary_text`, per-app aspect options App default/Full screen/Half screen/Device/16:9/3:2/4:3); ours omitted both.
- **Status**: open at audit; ported in batch 40 (own-code Step-0).

## BUG-086 — Apps dashboard dynamic tiles (Screen time / Cloud media app) absent (S4)
- **Area**: Settings / Apps dashboard
- **Title**: Reference shows "Screen time" (Digital Wellbeing tile) and "Cloud media app" (role tile) rows at the pinned `dashboard_tile_placeholder` position (order 10); ours omits both.
- **Status**: open — decided batch 41 (2026-12-16): pinned `DashboardTilePlaceholderPreferenceController` confirms these are runtime-injected tiles from external providers (Wellbeing app / media role holder); the preview has no tile-provider registry and no Wellbeing surface, so rows would be dead controls. Deferred until a tile-provider/launcher-app launch path exists; not a fix.

## BUG-087 — Desktop preview crashes on unlock: NoClassDefFoundError TaskWindowsKt (S2)
- **Area**: Desktop preview (`:hui-os:run`) / launcher composition
- **Title**: On unlock (first `BubbleBarOverlay` composition at `HuiPhoneRoot.kt:208`) the app throws `java.lang.NoClassDefFoundError: com/hui/launcher/ui/TaskWindowsKt` (caused by `ClassNotFoundException` from the app classloader) and shows the Compose error dialog over the lockscreen. Headless harness (`verifyPhone`) never reproduced it.
- **Root cause**: stale incremental compile outputs — `TaskWindows.kt` source mtime (Dec 14 23:38) was newer than its class file (Dec 14 23:28) while Gradle reported UP-TO-DATE; the `run` classpath picked up stale launcher outputs missing the class. Jar/class contents verified correct after clean.
- **Fix**: `:hui-launcher:clean` rebuild; relaunched preview boots, unlocks, and renders Settings with no error (verified live via screen capture, 2026-12-16).
- **Status**: fixed (batch 44). If it recurs, clean `hui-launcher/build` + `hui-os/build` before debugging code.
