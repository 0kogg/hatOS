# AGENTS.md — hatOS Engineering & Fidelity Rules

This file captures durable repository rules for contributing to **hatOS**. Read this at the start of every session.

## 1. Project Identity & Scope Boundaries
- **Public name**: **hatOS** (exact capitalization). Repo target: `https://github.com/0kogg/hatOS/` (Apache License 2.0).
- **Distinct from `bUI`**: Do not rebrand hatOS docs, window titles, package names, or UI text to `bUI` or `breezeUI`. Internal Kotlin/Gradle identifiers (`:hui-tokens`, `:hui-systemui`, `:hui-launcher`, `:hui-settings`, `:hui-apps`, `:hui-os`, `com.hui.*`, `HuiPhoneRoot`) stay intact.
- **No invented branding on emulated Android surfaces**: Emulated OS surfaces (Lock Screen, Shade, Launcher, Settings, Apps) must reflect stock **Pixel Android 17 QPR2** (`android17-qpr2-release`).
- **Host independence**: hatOS is a standalone Kotlin + Jetpack Compose / Compose Multiplatform (Skiko) JVM library and desktop/headless preview (`HuiHeadlessHost`). Never require an Android runtime, emulator, or Android SDK at runtime. Reference Android tooling is strictly for development research and verification.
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
