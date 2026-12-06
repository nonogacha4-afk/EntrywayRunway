# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Token-Efficient Line-Indexed Navigation Map (`v1.0.6`). Read this map first and `read_file` only exact target line ranges.

## Build & Manifest
- `gradle/libs.versions.toml` — Version catalog (AGP 8.9.1, Kotlin 2.1.20, Compose BOM 2025.05.00, CameraX 1.4.2, ONNX Runtime Android 1.21.0, Coil 2.7.0, ExifInterface 1.4.0)
- `app/build.gradle.kts` (`L1–L56`) — `com.entryway.runway`, `compileSdk 36`, `targetSdk 35`, `minSdk 26`, `versionCode 7`, `versionName 1.0.6`
- `app/src/main/AndroidManifest.xml` (`L1–L45`) — `android:largeHeap="true"`, Permissions (`INTERNET`, `REQUEST_INSTALL_PACKAGES`, `CAMERA`, `READ_MEDIA_IMAGES`) + `FileProvider`
- `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png` — Character-illustrated Sisters & Teddy Bear Adaptive Icon (`432x432` safe-zone, Google Flow `Nano Banana Pro` 2K)
- `app/src/main/res/drawable-nodpi/ic_cutout_scissors.png` — Transparent watercolor craft scissors (`192x192`, Google Flow `Nano Banana Pro`)
- `app/src/main/java/com/entryway/runway/MainActivity.kt` — Edge-to-edge host activity

## Domain, Data & Media Layer
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` (`L38+`) — `MainTab`, `SeasonPreset`, `WeatherType`, `OutfitRecord`, `ImportCandidate`, `RunwayBackdrop`
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` (`L16+`) — Atomic JSON storage (`outfits.json`), cutout/original PNG files, `MediaStore` export
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` (`L22+`) — GitHub Releases checker, streaming APK downloader to `cache/updates/`, `FileProvider` installer
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` (`L35+`) — `classifySelected` (filter-free cross-month conflict & undated EXIF separation) + legacy `classify`
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` (`L24+`) — `MediaStore` scan, EXIF `DateTimeOriginal` (`yyyy.MM.dd`), upright orientation decode
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt`:
  - `L57–L132`: `modelFile`, `isModelDownloaded`, `ensureModelDownloaded` (BRIA RMBG-1.4 INT8 `42.3MB`, deletes legacy 109MB BiRefNet)
  - `L133–L167`: `extractForegroundCutout` (ephemeral `BASIC_OPT`, CPU arena disabled, 2 threads, `use {}` native free)
  - `L168–L281`: `runRmbgInference`, `createInputTensor`, `extractNormalizedMatte`
  - `L282–L500`: `buildCutoutBitmap`, `computeEuclideanDistanceSq` (`#FFFDF9` paper-sticker border)

## UI & State (`ui/`)
- `ui/theme/Theme.kt` (`L1–L42`) — Editorial palette (`#FAF8F5`, `#FFFFFF`, `#C86D44`, `#EBE6DF`)
- `ui/components/OutfitImageHelper.kt` — `OutfitRecordVisual`, `CandidateVisual`, `resolveDrawableId`
- `ui/components/CutoutScanningOverlay.kt` (`L85–L225`) — `randomCutoutCaptions()` (32 shuffled Korean captions, tap-to-next) & `CutoutScanningOverlay` with gliding `ic_cutout_scissors`
- `ui/MainApp.kt` (`L46–L215`) — Scaffold, Galaxy system `BackHandler`, 4-tab watercolor bottom bar
- `ui/MainViewModel.kt`:
  - `L98–L196`: `MainUiState`, `growthLineup`, `confirmedImportItems`
  - `L238–L431`: `selectTab`, `openCameraForDate`, Calendar month/weather/drag/undo actions
  - `L433–L592`: Camera actions + `saveCapturedPhoto` (fast background Calendar flow when model ready)
  - `L593–L715`: `importSinglePhotoForDate`, `confirmBgCutoutSaveOriginal`, `dismissBgCutoutFailure`
  - `L717–L922`: Filter-free import actions, `clearImportCandidates`, `setConflictReplace`, `startBatchImport`
  - `L924–L1049`: Runway actions & `toggleStickerBorder` / `preDownloadCutoutModel`
  - `L1051–L1130`: `checkForAppUpdate`, `downloadAndInstallUpdate`, `withReclassifiedImport`
- `ui/screens/CalendarScreen.kt`:
  - `L101–L560`: `CalendarScreen` + live background cutout banner (`ic_cutout_scissors` + shuffled captions)
  - `L560–L1095`: Action sheet, failure dialog, Year-Month picker, `RMBG-1.4` settings/update sheet
  - `L1097–L1238`: `CalendarDayCell` (empty & filled long-press menu + drag-drop move/swap + processing scissor spinner)
  - `L1239–L1570`: `SeasonalArtwallStage` & `WeatherParticleCanvas`
- `ui/screens/CameraScreen.kt` (`L87–L597`) — CameraX + `navigationBarsPadding`, target-date pill, guides, `CutoutScanningOverlay`
- `ui/screens/ImportScreen.kt` (`L71–L860`) — Filter-free multi-photo picker with EXIF date/time, `CutoutScanningOverlay`, conflict & result sheets
- `ui/screens/RunwayScreen.kt` (`L53–L510`) — `1주 쇼` / `5년 성장`, 7 backdrops + custom backdrop, poster PNG export

## Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` — Unit tests for `classifySelected`, half-open window, date range filter & conflict separation
