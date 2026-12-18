# AGENTS.md — Aurora Engineering & Fidelity Rules

This file captures durable repository rules for contributing to **Aurora**. Read this at the start of every session.

> **Rebrand (2026-12-16, owner-directed):** public name is now **Aurora** (formerly hatOS). Docs, window titles, package/installer names and user-visible branding text use Aurora. Internal Kotlin/Gradle identifiers (`:hui-tokens`, `:hui-systemui`, `:hui-launcher`, `:hui-settings`, `:hui-apps`, `:hui-os`, `com.hui.*`, `HuiPhoneRoot`, `rootProject.name`, copyright attribution lines) stay unchanged — renaming them would break the build for no user benefit. This overrides the previous hatOS public-name rule below.

## 1. Project Identity & Scope Boundaries
- **Public name**: **Aurora** (exact capitalization; formerly hatOS, rebranded 2026-12-16). Repo target: `https://github.com/0kogg/hatOS/` (Apache License 2.0; remote URL unchanged by the rebrand).
- **Distinct from `bUI`**: Do not rebrand Aurora docs, window titles, package names, or UI text to `bUI` or `breezeUI`. Internal Kotlin/Gradle identifiers (`:hui-tokens`, `:hui-systemui`, `:hui-launcher`, `:hui-settings`, `:hui-apps`, `:hui-os`, `com.hui.*`, `HuiPhoneRoot`) stay intact.
- **Emulated surfaces**: Emulated OS surfaces (Lock Screen, Shade, Launcher, Settings, Apps) must reflect stock **Pixel Android 17 QPR2** (`android17-qpr2-release`) layout/content/values; product branding text on those surfaces reads **Aurora** (owner-directed rebrand, 2026-12-16).
- **Host independence**: Aurora is a standalone Kotlin + Jetpack Compose / Compose Multiplatform (Skiko) JVM library and desktop/headless preview (`HuiHeadlessHost`). Never require an Android runtime, emulator, or Android SDK at runtime. Reference Android tooling is strictly for development research and verification.
- **Module separation**: Preserve clean boundaries matching AOSP across `:hui-tokens`, `:hui-systemui`, `:hui-launcher`, `:hui-settings`, `:hui-apps`, and `:hui-os`. Never import `legacy/` or read dimensions/colors/behavior from `legacy/`.

## 2. Source Priority & Provenance Rules
1. **AOSP source (`android17-qpr2-release`)**:
   - Primary pinned revisions in `reference/aosp/SOURCES.json`:
     - `platform/build` `BUILD_ID=CP4A.261205.010` (`android17-qpr2-release`)
     - `frameworks/base`: `008444ab4b0b846a884dcbe6de97d8d5cd4e7451`
     - `frameworks/libs/systemui`: `0299634ef3abacd2110085a93bbd5ae8752c3950`
     - `packages/apps/Launcher3`: `91b64952f67240db038e90bfeed2c7e297697d9c`
   - Never substitute `aosp-main` or other Android versions silently.
2. **Official signed Pixel APKs & Factory Images (QPR2 matching build)**:
   - Pixel APK resources override AOSP where Pixel hardware/software visibly differs; record exact APK version + resource name in `PORTING.md`. No modded APKs (no GCam/AGC/Celso mods).
3. **Reference rendering**:
   - Plain AOSP Android 17 QPR2 GSI / Emulator (plus Pixel image/owner screenshots where Pixel-only) for side-by-side diffs.
4. **Licensing & proprietary assets**:
   - Repo license is **Apache License 2.0** (`LICENSE`, `NOTICE`). Preserve upstream Apache headers with `"Modified for hatOS"` notes.
   - Never commit `.apk`, `.apkm`, `.xapk`, `.img`, factory images, apktool/jadx dumps, or proprietary Google drawables/layouts/strings/wallpapers/sounds. Runtime audio and proprietary assets belong under gitignored `extracted/` via `scripts/fetch-proprietary-assets.ps1`.
   - Always check `git status --ignored` before committing.

## 3. Code & Token Discipline
- Every color, dimen, radius, typography style, shape, blur value, interpolator, spring (`ExpressiveMotionTokens` / AOSP code-defined springs), and threshold lives in `:hui-tokens` (or module token files) with a source path/resource comment. No unreferenced magic numbers or guessed Compose defaults in UI files.
- Resolve resources dynamically for `UiConfiguration` (Pixel 10 primary: `1080x2424`, `2.625f` density, `fontScale=1.0`, `120 Hz`, light & dark; secondary: Pixel 10 Pro XL, landscape, RTL, `fontScale=1.3`/`2.0`, 3-button nav).
- No stub toggles, TODO placeholders, or dead controls.

## 4. Storage Safety & Bounded Temporary Research Lifecycle
- Before downloading APKs/images/packages or unpacking archives, inspect mount points and available disk space (`[System.IO.DriveInfo]::GetDrives()` on Windows; `df`/`du`/`findmnt`/`btrfs filesystem usage` on Linux/BTRFS) and estimate peak simultaneous usage.
- Fetch only the exact minimal source files (via Gitiles `?format=TEXT` with `curl.exe`) or single target APKs needed for the active batch. Never clone full AOSP.
- Clean up disposable archives, extracted temp dirs, and raw `.b64` scratch files as soon as constants/assets are verified and recorded in `PORTING.md` / `reference/aosp/SOURCES.json`. Keep temporary working artifacts strictly inside gitignored `scratch/`, `apks/`, `extracted/`.

## 5. Verification Gates & Progress Vocabulary
Use only these exact status labels in `PROGRESS.md`:
- `not started` — not yet implemented from authoritative source.
- `in progress` — partially ported or desktop approximation only.
- `ported` — implemented from source, unit/headless tests incomplete.
- `source verified` — implementation + unit tests + headless `HuiHeadlessHost` / `verifyScreens` checks match AOSP/APK constants and motion/layout math.
- `matched with exceptions` — source verified and/or reference verified with explicit, documented host/platform gaps logged in `FIDELITY.md`.
- `reference verified` — side-by-side Pixel/AOSP Android 17 QPR2 reference capture comparison passes (`±1px` layout tolerance at reference density).
- `blocked` — exact missing external binary, APK, system image, or emulator capability logged with concrete requirement.

**Never claim `reference verified` or mark a `PROGRESS.md` checkbox `[x]` solely from desktop builds or self-captured screenshots.**

## 6. Windows Toolchain Notes
- Use Java 21 (`C:\Users\BeePro\AppData\Local\Programs\temurin-21\jdk-21.0.13.1+2`) and `powershell` (5.1).
- Validate AOSP pinned reference hashes with: `powershell -ExecutionPolicy Bypass -File scripts/verify-aosp-reference.ps1`
- Run unit tests, checks, and headless captures with: `.\gradlew.bat check :hui-os:verifyScreens --console=plain`

## 7. Linux Toolchain Notes (CachyOS / BTRFS, verified 2026-12-15)
- The system JDK is 27, which Gradle 8.13 cannot run. Use a project-local Temurin 21 in git-ignored `scratch/jdk21` (about 350 MB, agent-installed, needed for builds): `export JAVA_HOME=$PWD/scratch/jdk21` then `sh ./gradlew check --console=plain` (`gradlew` lacks the exec bit; do not change tracked file modes).
- Run `check` and `:hui-os:verifyScreens` as separate invocations: together they got the JVM SIGTERM-killed (exit 143) on the 7 GB machine.
- Gradle home is `~/.local/share/gradle`. Gitiles rate-limits (HTTP 429) after roughly 20 rapid requests; fetch single files with `?format=TEXT | base64 -d`, list directories with `?format=JSON` (strip the `)]}'` first line), and avoid recursive tree walks.
- The 8 proprietary sound assets are optional local imports; the token test must pass without them.
- `verifyScreens` can fail spuriously under memory pressure (JVM SIGTERM exit 143, or the timing-sensitive 'Navigation pill did not return home' check). Re-run it alone before treating a failure as a regression. Do not `pkill -f` patterns that also match your own shell command.
- On this 7 GB host, `:hui-os:auditClock` and `:hui-os:verifyScreens` (JavaExec tasks) die with exit 143 unless the forked JVM heap is capped: prefix runs with `JAVA_TOOL_OPTIONS="-Xmx768m"` (verified 2026-12-16 for both tasks; the Gradle daemon keeps its own heap). A 1536m cap still died on `verifyScreens`.
- APKMirror downloads (research-only, gitignored `scratch/apks/`): fetch the variant page with a cookie jar, take the `download/?key=...` href, GET it for the interstitial, then GET the `download.php?id=...&key=...` link in that page (`#download-link`). Extract the `.apkm` bundle and read `resources.arsc` with `scratch/arsc.py` (stdlib-only; filter `[default]` configs). Delete the bundle/extracts after recording values in `PORTING.md`.
- **Android SDK is permanent**: keep `scratch/android-sdk` (cmdline-tools + platform-tools + platforms;android-36 + emulator + google_apis x86_64 image, ~5.4GB) across sessions — do not delete and re-download it between batches (owner direction 2026-12-18: wastes network and disk writes). Delete only under a genuine storage emergency, and log it. The `hatOSRef36` AVD (1080×2424@420, 2 cores, 3072MB) definition lives in `~/.android/avd/`; recreate its config edits if the home dir is wiped. Boot headless with `-gpu swiftshader_indirect -no-snapshot -wipe-data` for a clean state; guest clock can be aligned to the harness (Dec 14 09:41) via `adb root` + `date 121409412026.00` after disabling `auto_time`.
