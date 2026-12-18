# ADR-0005: 10,000+ Star Production Stack & Deep UX Domain Modules

- **Status**: Accepted (`v4.13.0+`)
- **Context**: An ecosystem audit filtered GitHub open-source tools by `>= 10,000` stars and Compose/Kotlin compatibility. Three production dependencies plus two domain/UX patterns were selected to eliminate memory-leak blind spots, modernize image loading, add lightweight vector motion, and harden both the in-app updater and manual cutout brush editor.

## Decision
1. **Verified 10k+ Star Dependencies**:
   - **Image Pipeline (`coil-kt/coil`, `3.2.0`)**: Migrated `coil.compose` -> `coil3.compose` across `OutfitImageHelper`, `EditorialRunwayCatwalk`, and `RunwayLookbookAndSheets`.
   - **Vector Motion (`airbnb/lottie-android`, `lottie-compose:6.6.7`)**: Added self-contained Bodymovin vector resource `res/raw/lottie_cutout_sparkle.json` (`~2 KB`) for `CutoutScanningOverlay` and `CalendarSettingsSheet` (`UpToDate` / `ReadyToInstall`).
   - **Debug Memory Guard (`square/leakcanary`, `2.14`)**: Added via `debugImplementation` only (zero release APK size impact) to catch retained cutout/panorama bitmaps during development.
2. **In-App Updater Telemetry & Cancelability (`komi-store` pattern)**:
   - Extracted pure formatter & integrity validator into `domain/DownloadProgressTracker.kt` (`DownloadProgressSnapshot`, throughput calculation, truncated-APK rejection).
   - `AppUpdater.downloadApk` checks `coroutineContext.ensureActive()`, throttles progress emission (`~120ms`), cleans `.part` files on cancellation/error, and validates file size before atomic rename; `CalendarSettingsSheet` supports live MB/s telemetry, download cancellation, and one-tap retry.
3. **Brush Editor Undo/Redo & Live Cursor (`ImageToolbox` pattern)**:
   - Extracted pure immutable history stack and radius geometry into `domain/BrushEditorHistory.kt`.
   - `CutoutBrushEditorModal` now provides full **Undo / Redo**, a live floating double-contrast brush radius ring during drags, and a continuous fine thickness slider (`0.015f..0.14f`).

## Consequences
- Pure Kotlin unit coverage grows from `27` to `36` tests across `8` suites with zero Android instrumentation dependency.
- Debug builds monitor heap leaks automatically while release builds stay slim (`0 B` LeakCanary footprint).
