# HUI OS desktop port

The active build connects the token foundation, launcher/widgets, lockscreen, SystemUI, Settings and local apps. The preserved earlier implementation is in `legacy/` and the `legacy-v1` tag. This is a Compose Desktop JVM preview; full Android/Pixel fidelity remains tracked in `PROGRESS.md`.

Run `test-hui.bat` from Windows, or use Java 21 and run:

```powershell
.\gradlew.bat :hui-os:run
```

The preview starts locked. Swipe up or tap the fingerprint to unlock. The default mode is Swipe. Security settings can enable preview PIN `1234`, password `android`, or pattern `1–2–3–6–9`. Draw the pattern or select dots individually and press Unlock.

Swipe horizontally between home pages; swipe up or click search for All apps. Long press an app for Home actions, or empty workspace for Home settings, Widgets and Wallpaper & style. Widgets support search/add, long-press movement, collision checks, removal and grid-snapped resizing from their lower corner handle. Tap the navigation pill for Home; hold it for recents; swipe horizontally along it to switch recent apps. Escape or edge swipes go back. Three-button navigation is available in Settings.

Pull down from the left side of the status bar for notifications, or the rightmost quarter for Quick Settings. QS icon targets toggle state; labels/long press open details. Its editor supports add/remove/reorder and compact/wide tiles. Settings shares those values with the shade and launcher. F2 locks, F3 opens Power, F4 opens Volume; double-clicking the status bar also locks. Preview time follows Asia/Ho_Chi_Minh.

Calculator supports arithmetic/scientific expressions and history. Phone/Messages run local call/chat flows. Clock supports alarms, a timer and stopwatch/laps; timekeeping continues outside the app. Contacts routes to local call/message views. Camera creates synthetic gallery scenes; Files uses sample documents. Mail, maps and browser explicitly show their disconnected state. No radio, telephone, camera, recording or account service is connected. Recent Apps shows live app cards. Choose **Split screen** on a card, select a second app, and drag the divider to resize the panes. Expand either pane from its title bar, or select **Resume split** in Overview after leaving the pair. See [FIDELITY.md](FIDELITY.md) for remaining source/layout differences.

Launcher/widget and system preferences are saved in `hui-os/local-data/` when launched with Gradle. Conversation/call/clock/gallery data currently lasts for the running preview session.

Validate with:

```powershell
.\gradlew.bat check :hui-os:verifyScreens
```

Press F6 to simulate an incoming call. Expand a notification to dismiss it or snooze it for one minute. In Messages, use the attachment button to add a photo from the preview gallery. In Camera, open the options button to change the shutter timer, crop ratio, or grid.

`check` includes profile/font/math, navigation, preference, security, notification and app behavior checks. `verifyScreens` produces 55 desktop captures and tests touch flows including widget resizing, split screen, incoming calls and pattern unlock. Captures are written to `hui-os/build/verify-screens/`.

Pinned AOSP reference URLs, commits and hashes are recorded in [reference/aosp/SOURCES.json](reference/aosp/SOURCES.json). Verify them with `pwsh -File scripts/verify-aosp-reference.ps1`; add `-Fetch` to retrieve the same immutable snapshots.

Work remaining is tracked in [PROGRESS.md](PROGRESS.md); source provenance is in [PORTING.md](PORTING.md).
