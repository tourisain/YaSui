# Changelog

## 1.2.3 — 2026-12-18

- Added a pure-Java ZIP extraction path for unencrypted ZIP files, so the most common extraction case no longer depends on native libarchive or 7-Zip.
- Kept native 7-Zip as the fallback for encrypted ZIP/7Z/RAR and as the primary path for 7Z/RAR.

## 1.2.2 — 2026-12-18

- Extraction now uses native 7-Zip on arm64/armv7 for 7Z/ZIP/TAR/RAR and other supported archives, bypassing the libarchive read path that could crash.
- Added safe no-password placeholder to prevent 7-Zip from waiting on stdin for encrypted archives.
- Filters symlinks and paths outside the extraction root before publishing to Downloads.

## 1.2.1 — 2026-12-18

- Fixed an extraction crash caused by the native `readDataIntoFd` path; extraction now streams blocks through `readData` into `FileOutputStream` and always seals the entry with `readDataSkip`.

## 1.2.0 — 2026-12-18

- Added Chinese / English UI with a language switch.
- Simplified settings and added developer contact `tourisain@163.com`.
- Added persistent compression history with share and clear actions.
- Added YaSui PQ vault: AES-256-GCM + Argon2id, custom authenticated container, decryptable in YaSui.
- Added direct archive encryption from the result sheet.
- Added external archive password recovery: manual password, custom dictionary, built-in weak-password list and CPU mask brute force.
- Added a recovery dialog for external encrypted ZIP/7Z/RAR archives.
- Kept the existing password-protected extraction and native 7-Zip path.
- GPU brute force is not included: Android has no portable GPU crypto backend for 7z/ZIP/PQ-vault KDFs; recovery currently uses CPU threads.

## 1.1.3 — 2026-12-17

- Automatic parallel ZIP for large multi-file sets, license assets and final dependency alignment.

## 1.1.2 — 2026-12-17

- Added automatic parallel-deflate ZIP for large multi-file sets.
- Explicit native runtime loading, stale cache cleanup and final release verification.

## 1.1.1 — 2026-12-17

- Final polish: timestamped extraction folders, adaptive memory limits and keyboard-safe option sheets.

## 1.1.0 — 2026-12-17

- Added native 7-Zip JNI engine for arm64-v8a and armeabi-v7a.
- Added multi-threaded 7Z, 64 MB LZMA2 dictionary, AES-256 encryption, hidden file names, split volumes and optional integrity verification.
- Added TAR.ZST with Zstandard levels 3 / 9 / 19 and multi-threading; removed the legacy TAR.BZ2 option.
- Added adaptive multi-threading for TAR.XZ.
- Switched libarchive formats to direct content-URI streaming and direct MediaStore output.
- Preserved original file timestamps.
- Added archive extraction through libarchive, with password support and path traversal protection.
- Added foreground service for long-running compression and extraction.
- Added adaptive dictionary/thread limits based on device memory.

## 1.0.0 — 2026-12-17

- First YaSui release.
- ZIP, 7Z, TAR, TAR.GZ, TAR.BZ2 and TAR.XZ compression.
- Fast / Balanced / Max compression levels.
- Apple-white, minimal interface with liquid-glass buttons.
- Instrument Serif italic Y app icon on white.
- Fixed release signing, certificate pinning and automatic Android version bumping.
