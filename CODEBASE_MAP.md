# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Token-Efficient Line-Indexed Navigation Map (`v1.0.8`). Read this map first and `read_file` only exact target line ranges.

## Build & Manifest
- `gradle/libs.versions.toml` — Version catalog (AGP 8.9.1, Kotlin 2.1.20, Compose BOM 2025.05.00, CameraX 1.4.2, ONNX Runtime 1.21.0, ML Kit Subject Segmentation 16.0.0-beta1, Coil 2.7.0)
- `app/build.gradle.kts` (`L1–L75`) — `com.entryway.runway`, `compileSdk 36`, `targetSdk 35`, `minSdk 26`, `versionCode 9`, `versionName 1.0.8`
- `app/src/main/AndroidManifest.xml` (`L1–L49`) — `android:largeHeap="true"`, `subject_segment` ML Kit metadata, Permissions + `FileProvider`
- `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png` — Character-illustrated Sisters & Teddy Bear Adaptive Icon (`432x432` safe-zone, Google Flow `Nano Banana Pro` 2K)
- `app/src/main/res/drawable-nodpi/ic_cutout_scissors.png` — Transparent watercolor craft scissors (`192x192`, Google Flow)
- `app/src/main/res/drawable-nodpi/ic_settings_gear.png` — Transparent terracotta watercolor cogwheel icon (`128x128`, Google Flow)
- `app/src/main/java/com/entryway/runway/MainActivity.kt` — Edge-to-edge host activity

## Domain, Data & Media Layer
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` (`L38+`) — `MainTab`, `SeasonPreset`, `WeatherType`, `OutfitRecord`, `ImportCandidate`, `RunwayBackdrop`
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` (`L16+`) — Atomic JSON storage (`outfits.json`), cutout/original PNG files, `MediaStore` export
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` (`L22+`) — GitHub Releases checker, streaming APK downloader to `cache/updates/`, `FileProvider` installer
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` (`L35+`) — `classifySelected` (filter-free cross-month conflict & undated EXIF separation) + legacy `classify`
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` (`L24+`) — `MediaStore` scan, EXIF `DateTimeOriginal` (`yyyy.MM.dd`), upright orientation decode
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt`:
  - `L38–L42`: `CutoutMode` (`QUALITY` RMBG-1.4 / `SPEED` Google ML Kit Subject Segmentation)
  - `L60–L135`: `modelFile`, `isModelDownloaded`, `ensureModelDownloaded` (BRIA RMBG-1.4 INT8 `42.3MB`, deletes legacy 109MB BiRefNet)
  - `L140–L235`: `extractForegroundCutout(..., mode)` + `runGoogleSubjectSegmentation` (ModuleInstall + `foregroundConfidenceMask`) + `prepareRefineInput`
  - `L206–L319`: `runRmbgInference`, `createInputTensor`, `extractNormalizedMatte`
  - `L320–L540`: `buildCutoutBitmap`, `computeEuclideanDistanceSq` (`#FFFDF9` paper-sticker border)

## UI & State (`ui/`)
- `ui/theme/Theme.kt` (`L1–L42`) — Editorial palette (`#FAF8F5`, `#FFFFFF`, `#C86D44`, `#EBE6DF`)
- `ui/components/OutfitImageHelper.kt` — `OutfitRecordVisual`, `CandidateVisual`, `resolveDrawableId`
- `ui/components/CutoutScanningOverlay.kt` (`L95–L315`) — `randomCutoutCaptions()` (32 shuffled Korean captions, tap-to-next) & `CutoutScanningOverlay` (360° perimeter `ic_cutout_scissors` + falling paper confetti scraps)
- `ui/MainApp.kt` (`L46–L218`) — Scaffold, Galaxy system `BackHandler`, 4-tab watercolor bottom bar
- `ui/MainViewModel.kt`:
  - `L98–L200`: `MainUiState`, `growthLineup`, `confirmedImportItems`
  - `L240–L435`: `selectTab`, `openCameraForDate`, Calendar month/weather/drag/undo actions
  - `L437–L610`: Camera actions + `saveCapturedPhoto` (fast background Calendar flow + live preview bitmap)
  - `L611–L805`: `importSinglePhotoForDate`, `minimizeBgCutoutModal`, `refineExistingCutout` (2nd-pass refine with Undo), failure fallback
  - `L806–L1020`: Filter-free import actions, `clearImportCandidates`, `setConflictReplace`, `startBatchImport`
  - `L1021–L1240`: Runway actions, `toggleStickerBorder` / `preDownloadCutoutModel`, `checkForAppUpdate`, `downloadAndInstallUpdate`
- `ui/screens/CalendarScreen.kt`:
  - `L101–L575`: `CalendarScreen` + full-size Paper-Doll Cutout Modal (`380dp`, `ContentScale.Fit`, minimize to bottom pill)
  - `L576–L1215`: Action sheet (`한 번 더 누끼 따기`), failure dialog, Year-Month picker, `RMBG-1.4` settings/update sheet
  - `L1216–L1355`: `CalendarDayCell` (empty & filled long-press menu + drag-drop move/swap + processing scissor spinner)
  - `L1356–L1705`: `SeasonalArtwallStage` (`추가 누끼` pill in SINGLE mode) & `WeatherParticleCanvas`
- `ui/screens/CameraScreen.kt` (`L87–L602`) — CameraX + `navigationBarsPadding`, target-date pill, guides, `380dp` `ContentScale.Fit` preview + `CutoutScanningOverlay`
- `ui/screens/ImportScreen.kt` (`L71–L866`) — Filter-free multi-photo picker with EXIF date/time, `360dp` `ContentScale.Fit` `CutoutScanningOverlay`, conflict & result sheets
- `ui/screens/RunwayScreen.kt` (`L53–L510`) — `1주 쇼` / `5년 성장`, 7 backdrops + custom backdrop, poster PNG export

## Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` — Unit tests for `classifySelected`, half-open window, date range filter & conflict separation
