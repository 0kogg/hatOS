# NICEPHONELAD — BreezeOS (Android-Inspired M3 Expressive OS Spec)

> **Brand:** **Breeze** (OS: **BreezeOS**) · **Logo:** Minimal wind-gust / breeze glyph  
> **Status:** Living Architecture & UI Specification (v0.2)  
> **Rendering Target:** Off-screen Java2D (`BufferedImage` + `Graphics2D` on worker thread) → ABGR `DynamicTexture` → 3D Phone Mesh + Raycast Input (informed by HandyPhone & Strenthphone), backed by Android-style `TelecomService` / `ConnectivityManager` wiring (informed by Mobile Networks).

---

## 1. Visual & Interaction System (Material 3 Expressive)

### 1.1 Virtual Canvas & Grid
* **My design decision (not in M3):** Logical OS canvas of **`360 × 760` dp**, rasterized at **`2×` (`720 × 1520` px)** (user-configurable scale in performance settings).
* **My design decision (not in M3):** Outer screen horizontal margin **`16dp`**, standard element gap **`8dp`–`12dp`**, status bar height **`24dp`**, bottom gesture pill area **`20dp`**.

### 1.2 Color System (Dynamic Material You)
* **From M3:** 26 standard color roles across six groups (`primary`, `secondary`, `tertiary`, `error`, `surface`, `outline`) plus `inverse` (`inverseSurface`, `inverseOnSurface`, `inversePrimary`) and 5 tone-based surface container levels (`surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`). Surface colors are strictly **tone-based**, never elevation-derived overlays.
* **From M3:** HCT color space (`hue` 0–360, `chroma`, `tone` 0–100) generated from a single source color via **Material Color Utilities** (wallpaper quantization or user-picked seed color), producing light/dark themes and three contrast levels (**Standard**, **Medium** min `3:1`, **High** `7:1` on card content).
* **From M3:** Role pairings & accent hierarchy:
  * **Primary** (`primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`) — highest-emphasis actions (FAB, primary CTA, active call answer, Send).
  * **Secondary** (`secondary`, `onSecondary`, `secondaryContainer`, `onSecondaryContainer`) — active nav indicator pill, active nav label, tonal buttons, filter chips.
  * **Tertiary** (`tertiary`, `onTertiary`, `tertiaryContainer`, `onTertiaryContainer`) — contrasting accents (special status, media/weather highlights, root/developer badges).
  * **Error** (`error`, `onError`, `errorContainer`, `onErrorContainer`) — static semantic urgency (incorrect PIN, SOS/no-service alerts, unread badge containers).
  * **Surfaces:** `surface` for app body; `surfaceContainer` for navigation bars and scrolled app bars; `onSurface` and `onSurfaceVariant` for text/icons.
  * **Outlines:** `outline` for important boundaries (text fields, `3:1` targets); `outlineVariant` for dividers and card borders.
* **My design decision (not in M3):** Optional **"Carrier Tint" toggle** in Settings that harmonizes the seed color or status pill with the player's connected mobile network.

### 1.3 Shape, Optical Roundness & Morphing
* **From M3:** 10-step corner radius scale:
  * `0dp` (None), `4dp` (Extra small), `8dp` (Small), `12dp` (Medium), `16dp` (Large), **`20dp` (Large increased)**, `28dp` (Extra large), **`32dp` (Extra large increased)**, **`48dp` (Extra extra large)**, and **Full** (fully rounded pill/circle).
  * Partial-corner sheets use `28dp` top corners (`CornerExtraLargeTop`).
* **From M3:** **Optical roundness** is mandatory for all nested containers:
  $$\text{inner radius} = \max(0,\; \text{outer radius} - \text{padding})$$
  *(Example: a `28dp` Quick Settings card with `12dp` padding uses `16dp` inner tiles).*
* **From M3:** **35-shape library** (`Circle`, `Pill`, `Sunny`, `Cookie7Sided`, `Clover4Leaf`, `Burst`, `Flower`, `Heart`, etc.) is reserved **strictly for visual/decorative elements** (avatars, photo crops, loading indicator morphs, optional launcher icon masks) and **never** on text-heavy containers.
* **From M3:** **Interactive shape morphing:**
  * Round buttons default to `Full`; square buttons use `12dp` (XS/S), `16dp` (M), or `28dp` (L/XL).
  * On press, buttons morph to a shared squarer radius: **`8dp`** (XS/S), **`12dp`** (M), **`16dp`** (L/XL).
  * Toggle buttons (and Quick Settings tiles) swap resting shape on selection: **round (unselected) ↔ square (selected)**.

### 1.4 Typography
* **From M3:** 30-style type scale (**15 baseline + 15 emphasized**, Major Second `1.125` ratio from `14sp` base). Baseline and emphasized share identical size and line height; only weight and tracking change:
  * **Display:** Large `57sp/64sp`, Medium `45sp/52sp`, Small `36sp/44sp` (Regular → Medium emphasized, `0sp` tracking).
  * **Headline:** Large `32sp/40sp`, Medium `28sp/36sp`, Small `24sp/32sp` (Regular → Medium emphasized).
  * **Title:** Large `22sp/28sp` (Regular → Medium); Medium `16sp/24sp`, Small `14sp/20sp` (Medium → **Bold** emphasized).
  * **Body:** Large `16sp/24sp`, Medium `14sp/20sp`, Small `12sp/16sp` (Regular → Medium emphasized).
  * **Label:** Large `14sp/20sp`, Medium `12sp/16sp`, Small `11sp/16sp` (Medium → **Bold** emphasized).
* **From M3:** Emphasized tokens are used **selectively** for exception/focus elements (lock-screen clock, active caller name, Speedtest Mbps readout, NetMonster dBm/5G tag, selected nav labels), never as the default everywhere.
* **My design decision (not in M3):**
  * **Brand** slot (`Display`, `Headline`, `Title large`): **`Google Sans Flex`** variable TTF (`ROND` + `opsz` axes).
  * **Plain** slot (`Title medium/small`, `Body`, `Label`): **`Roboto Flex`** variable TTF (`wght` `400`/`500`/`600` + `tabular-nums`).
  * **System/Code** slot (Bootloader, Fastboot, Terminal, NetMonster raw cell IDs): **`JetBrains Mono`** TTF.
  * **Icon Font:** **`Material Symbols Rounded`** variable TTF (`FILL` `0..1`, `wght` `400..600`, `GRAD`, `opsz`) from `google/material-design-icons`, enabling outlined inactive icons that smoothly morph to filled (`FILL=1`) active icons—just like Android 15/16/17.
  * **Smart Cold-Start Font Cache (`FontCacheManager`):**
    * **First launch (cold start):** Downloads `Google Sans Flex`, `Roboto Flex`, `Material Symbols Rounded` (+ `.codepoints`), and `JetBrains Mono` from Google Fonts / GitHub into `<gameDir>/config/breeze/fonts/` (writing `.sha256`/`.ready` markers), showing a lightweight status indicator or falling back cleanly to bundled minimal font if offline.
    * **Subsequent launches (warm start):** Zero network requests—loads straight from the local font cache on disk.
  * **Emoji fallback:** Bundled Twemoji PNG atlas (`TwemojiRegistry` pattern from Strenthphone).

### 1.5 Motion Physics (`Spatial` vs. `Effects`)
* **From M3:** Physics-based damped springs replace fixed duration/easing curves for all new motion so animations remain **interruptible**:
  * **Expressive Scheme (default):**
    * `fast.spatial`: damping `0.6`, stiffness `800` (switches, toggles, button press morphs)
    * `default.spatial`: damping `0.8`, stiffness `380` (Quick Settings shade, bottom sheets, dialogs, app open/close)
    * `slow.spatial`: damping `0.8`, stiffness `200` (full-screen transitions, lock-screen unlock)
  * **Standard Scheme (optional toggle / utilitarian screens like Terminal):**
    * `fast.spatial`: `0.9`, `1400` · `default.spatial`: `0.9`, `700` · `slow.spatial`: `0.9`, `300`
  * **Effects Springs (identical in both schemes — damping `1.0`, zero overshoot):**
    * `fast.effects`: `1.0`, `3800` · `default.effects`: `1.0`, `1600` · `slow.effects`: `1.0`, `800` (color transitions, opacity fades, scrims).
* **My design decision (not in M3):** Subtle stagger (`20ms–35ms` per item) for launcher icon reveal or notification list cascade, plus a "Reduce Motion" toggle in Accessibility that snaps spatial springs to `Standard` or instant transitions.

---

## 2. Android-Style OS Shell & Core Flows

### 2.1 System Chrome
1. **Status Bar (`24dp` height, design decision):**
   * **Leading:** Clock (`Label medium` emphasized) + compact notification glyphs.
   * **Trailing:** Active network badge (`5G` / `LTE` / `SOS` / `Wi-Fi`), signal bars, Sound/Vibrate/Silent icon, battery/charge or **Rooted (`#`)** indicator when enabled.
2. **Lock Screen & Always-On Look:**
   * Expressive centered two-line clock (`Display large` emphasized, `primary`/`onSurface`), date + weather chip (`At a Glance`), carrier pill (`No Service` / `SOS` / carrier name), stacked notification preview cards (`16dp` radius), and a swipe-up/tap unlock morph into the Launcher.
3. **Quick Settings & Notification Shade (Pull down from top):**
   * Two-stage spring pull (`default.spatial`):
     * **Compact:** 4 pill toggles + notification list.
     * **Expanded:** Brightness/screen-scale + volume sliders, 2-column **Expressive Toggle Tiles** (Wi-Fi, Mobile Data, Airplane Mode, Sound Mode, Selfie Light/Torch, GPS Beam, plus optional Root/Module tiles) that morph **round ↔ square** on toggle, and Settings/Power shortcuts at the bottom.
4. **Home Launcher & App Drawer:**
   * **At a Glance Header:** Date, weather/biome temp, or active call/music media pill.
   * **Grid:** **4 × 5** app grid + **4-slot Dock** (My design decision, not in M3) with optional M3 shape masks (`Circle`, `Square`, `Clover4Leaf`, `Cookie7Sided`) and Material You themed monochrome icon mode.
   * **Badges (From M3):** `Error` container + `On error` label; `6dp` dot (`3dp` radius) for boolean alerts or `16dp` pill (`8dp` radius, max 4 chars like `99+`) for counts.
   * **Search App Bar (From M3):** Anchored above dock or top of App Drawer (`surfaceContainer`, `Body large` hint), searching installed apps, contacts, settings, and map places.
5. **Navigation & Multitasking:**
   * **Bottom Gesture Bar (`20dp` area, design decision):** Tap/swipe up = Home; Back shortcut/edge-back = Back; Hold/swipe-up-hold = **Recents / App Switcher** (M3 Hero/Multi-browse Carousel of live app snapshots with `28dp` corners and "Clear all").
   * **In-App Navigation (From M3):** Use **Flexible Navigation Bar** (3–5 destinations, `surfaceContainer`, `secondaryContainer` active pill, `secondary` active label, filled active icon vs. outlined inactive icon) and **Small / Medium Flexible / Large Flexible App Bars** (collapsing to `Small` on scroll and shifting `surface` → `surfaceContainer`).
   * **Wait-time Indicators (From M3):** `<200ms` = none; `200ms–5s` = morphing M3 `Loading indicator`; `>5s` = `Wavy` or `Flat` `Progress indicator` (`4dp` track, `primary` active, `secondaryContainer` track).
6. **Hero Moments (From M3: 1–2 per product):**
   1. **Incoming Call / Active Call Morph:** Floating `inverseSurface` / `primaryContainer` pill banner expands via container-transform (`default.spatial`) into a full-screen pulsing caller card with expressive shape-cropped avatar and oversized Answer/Decline pill-to-square actions.
   2. **Speedtest / NetMonster Live Gauge:** Animated wavy/radial signal & throughput meter with emphasized `Display small` Mbps and dBm readouts.

---

## 3. Bootloader Unlocking, Rooting & Modularity Architecture

> **Core Goal:** Make the phone feel like a true tinkerer's Android device—stock and approachable out of the box, deeply customizable when unlocked, and cleanly extensible via Modules.

### 3.1 Device Partition & Boot Lifecycle
Every phone item / player device tracks persistent device state (NBT/data component + client/server profile):
1. **Boot Modes (`BootMode`):**
   * `NORMAL` — Standard Android-style boot splash → Lock Screen → OS.
   * `BOOTLOADER` (`Fastboot` screen) — Triggered via holding physical side **Power + Volume Down** on the 3D phone mesh, or via `Settings → Developer Options → Reboot to Bootloader`, or `Terminal`. Monospace UI (`JetBrains Mono`) displaying device codename, `BL State: LOCKED / UNLOCKED`, `Root: NONE / SYSTEMLESS`, and volume-key/click menu (`Start`, `Recovery`, `Toggle Lock State`, `Power Off`).
   * `RECOVERY` — Flashable `.zip`/module pack installer, cache wipe, module safe-mode (disables crashing modules if a bootloop occurs!).

### 3.2 Bootloader Unlocking Flow
1. **Locked by Default:** `oem_unlock_allowed = false`, `bootloader_unlocked = false`. Stock OS runs Verified Boot (only signed/built-in modules allowed).
2. **Unlocking Developer Options:** In **Settings → About Phone**, tapping **Build Number** 7 times unlocks **Developer Options** (showing an M3 Snackbar: *"You are now a developer!"*).
3. **OEM Unlocking Toggle:** Inside Developer Options, player flips **OEM Unlocking** (warns about security/wiping local app cache).
4. **Fastboot Unlock Confirmation:** Reboot to Bootloader → select **Unlock Bootloader** → hold/confirm warning screen → unlocks `bootloader_unlocked = true` (retains player SIM/carrier number and server-synced messages, clears local module/OS cache).

### 3.3 Rooting & Superuser (`Superuser` / Systemless Root)
* **How you root:** Once bootloader is unlocked, install/flash the **Root Package** via Recovery (or toggle systemless root in Developer Options / Root Manager app).
* **Root Manager App (Magisk-inspired M3 Expressive UI):**
  * Shows `Installed`, `Bootloader: Unlocked`, `Safe Mode` toggle, **Superuser** permission log, and **Modules** tab.
  * **Superuser Prompt:** When an app or module requests root (`RootBridge.requestRoot(appId)`), an M3 Expressive modal sheet prompts `Deny` / `Grant Once` / `Grant Always` with an optional countdown ring.
* **What Root Unlocks:**
  * **Client/Visual Power-User Features (Always allowed locally):**
    * Custom DPI & UI scale overrides, experimental M3 spring physics tuning (custom stiffness/damping sliders!), custom boot animations, status-bar `Root (#)` badge, local font/icon-pack/shader overrides, **Terminal** shell with root commands (`su`, `logcat`, `netinfo`, `modctl`).
  * **Telecom / Radio Power-User Features (Server-policy gated!):**
    * **NetMonster Pro / Band Locking:** Force-lock specific `RadioBand`s, view raw hidden tower coordinates/sector azimuths, log cell handovers to file.
    * **Carrier / Network Tweaks:** Custom carrier banner spoofing (visual), Wi-Fi hidden SSID scanner, optional carrier bypass/tethering tweaks **strictly gated by server config** (`allowRootRadioBypass` / `RadioAuthority` rules) so multiplayer balance cannot be cheated unfairly unless a server wants telecom-hacker gameplay.

### 3.4 Modular OS Architecture (`PhoneModule` System)
To keep the codebase flexible and future-proof, **nothing in the OS is a hardwired monolith**. Both built-in features and user/server add-ons use the same module contract:

* **`ModuleManifest` (JSON + Java entrypoint or data-driven pack):**
  * `id`, `name`, `version`, `author`, `minOsApi`, `requiresRoot` (`true`/`false`), `permissions` (`CAMERA`, `MICROPHONE`, `LOCATION`, `TELECOM`, `OVERLAY`, `ROOT_HOOK`).
* **Extension Points (`ModuleContext`):**
  1. **`AppRegistry`:** Register launcher apps (icon vector/image, M3 color role, notification badge supplier, `AppScreen` renderer).
  2. **`QuickTileRegistry`:** Register custom Quick Settings tiles.
  3. **`WidgetRegistry`:** Register Lock Screen / Home `At a Glance` widgets.
  4. **`ThemeHook` / `ShapeHook`:** Override Material You seed generation, icon masks, or motion scheme per screen.
  5. **`SystemHook` (requires Root):** Intercept status bar, lock screen, camera overlay, or telecom diagnostics UI.
  6. **`TelecomBackend` interface:** Decouples the OS from the world network implementation!
     * `MobileNetworksBackend` (towers, sector/MIMO panels, billing, roaming, SOS)
     * `DirectBackend` / `MockBackend` (for singleplayer/testing or servers without towers)
     * Future custom backends!
* **Safe Mode / Crash Isolation:** If any non-core or root module throws during `step()`/`render()`, `PhoneOS` catches it, disables the offending module, and surfaces a Material Snackbar + Recovery log instead of crashing the Minecraft client.

---

## 4. Android Telephony & Cellular Wiring Contract (`TelecomService`)
To keep **BreezeOS** 100% Android-like while staying cleanly decoupled from any single mod's world implementation, every cellular UI touchpoint reads/writes a single `TelecomSnapshot` & `TelecomActions` contract:

| OS Touchpoint | Wired Cellular Data / Action |
| :--- | :--- |
| **Status Bar** | `simPresent`, `carrierName`, `roaming`, `radioTech` (`5G`, `LTE`, `3G`, `SOS`, `NONE`), `signalBars` (`0–4`), `wifiConnected`, `airplaneMode` |
| **Lock Screen Carrier Pill** | Live carrier label, `Emergency calls only (SOS)`, or `No service` |
| **Quick Settings Tiles** | `Mobile Data` toggle (shows live tech/carrier subtitle), `Wi-Fi` toggle, `Airplane Mode` toggle (cuts radio + disables call/SMS TX) |
| **Settings → Network & Internet** | `SIM` slot card (phone number, carrier, roaming toggle, preferred network type `5G/LTE/3G`, data/SMS allowance from carrier plan), Wi-Fi networks list |
| **Phone / Dialer** | Outgoing call gating (normal vs. SOS emergency-only vs. no service), Simple Voice Chat / Opus bridge, incoming call ring + speaker/mute |
| **Messages** | Outgoing SMS delivery gating (queues/errors when `Airplane` or `No Service`), carrier/operator SMS channel |
| **NetMonster** | Live serving cell ID, tower name, `RadioBand` frequency, RSRP dBm, azimuth/sector angle, neighbor cells; **Rooted mode** unlocks Band Lock + raw azimuths |
| **Speedtest** | Throughput & latency sampled from `RadioSpeed` / Wi-Fi link quality |

---

## 5. Planned App Suite (Modularized)
* **Core (Phase 1):** Launcher, Settings (+ Material You & Developer Options), Root Manager, Terminal, Phone (Voice + Avatar Video + SOS), Messages (SMS, Groups, Voice Notes, Photos), Contacts.
* **Telecom & World (Phase 2):** NetMonster, Speedtest, Maps (+ In-world `RouteBeam` GPS), Carrier / Billing Portal.
* **Media & Extras (Phase 3):** Camera (Selfie + Tripod), Gallery, Feed (`Gram`/`scroll.in`), Music Player, Weather, Module Store, Mini-games.
