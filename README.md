# HUI OS desktop port

The active build contains the Section A token foundation and a working Section B launcher prototype. The preserved earlier implementation is in `legacy/` and the `legacy-v1` tag. This is a Compose Desktop JVM preview, not an Android system image or a Minecraft mod build.

Run `test-hui.bat` from Windows, or use Java 21 and run:

```powershell
.\gradlew.bat :hui-os:run
```

The preview now starts on the launcher. Swipe horizontally between home pages; swipe up or click the search pill to open All apps. Search filters local apps. Long press an app for Home actions, or empty workspace for Home settings and Wallpaper & style. Click the navigation pill to return Home; long press it for recent apps. Escape dismisses an overlay or returns Home. The drawer header supports swipe-down dismissal. Preferences and pinned apps are saved in `hui-os/local-data/launcher.properties` when launched with Gradle.

Apps open an explicit placeholder screen while Section F remains unimplemented. Recents currently shows app-symbol cards. Wallpaper, icon artwork, status data and weather are local fixtures. See [FIDELITY.md](FIDELITY.md) for differences from the reference target.

Validate with:

```powershell
.\gradlew.bat check :hui-os:verifyScreens
```

`check` includes the launcher's numeric/profile, navigation and preference checks. `verifyScreens` asserts key Section A values, captures tokens and launcher states, and sends touch events through the offscreen Compose host. Captures are written to `hui-os/build/verify-screens/` (`A01`–`A03`, `B01`–`B12`). They are implementation captures, not pixel-diff results against Pixel screenshots.

Work remaining is tracked in [PROGRESS.md](PROGRESS.md); source provenance is in [PORTING.md](PORTING.md).
