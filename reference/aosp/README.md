# Pinned AOSP references

These Apache 2.0 reference files are preserved for reviewing the port. They are not compiled as Android source. Original notices are retained; the Apache license is included alongside this file.

`SOURCES.json` records immutable Gitiles URLs and SHA-256 hashes for every snapshot, including the launcher XML resources compiled into the app.

Verified branch: `android17-qpr2-release`, retrieved on 2026-12-14.

- Launcher3: [`91b64952f67240db038e90bfeed2c7e297697d9c`](https://android.googlesource.com/platform/packages/apps/Launcher3/+/91b64952f67240db038e90bfeed2c7e297697d9c)
- Framework: [`008444ab4b0b846a884dcbe6de97d8d5cd4e7451`](https://android.googlesource.com/platform/frameworks/base/+/008444ab4b0b846a884dcbe6de97d8d5cd4e7451)
- SystemUI libraries: [`0299634ef3abacd2110085a93bbd5ae8752c3950`](https://android.googlesource.com/platform/frameworks/libs/systemui/+/0299634ef3abacd2110085a93bbd5ae8752c3950)

Run `pwsh -File scripts/verify-aosp-reference.ps1` from the project root to check the files. Add `-Fetch` to retrieve the same pinned bytes and verify them before writing. LF is enforced for these files by `.gitattributes`.

The port uses the framework's piecewise SP conversion tables, Launcher3's icon dimension aliases and step-down order, and the icon library's visibility factor. UI built around those primitives still has fidelity exceptions recorded in `FIDELITY.md`.
