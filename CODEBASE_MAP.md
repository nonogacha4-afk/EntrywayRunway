# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Token-Efficient Line-Indexed Navigation Map (`v1.0.16`). Read this map first and `read_file` only exact target line ranges.

## Build & Manifest
- `gradle/libs.versions.toml` — Version catalog (AGP 8.9.1, Kotlin 2.1.20, Compose BOM 2025.05.00, CameraX 1.4.2, ONNX Runtime 1.21.0, ML Kit Subject Segmentation 16.0.0-beta1, MediaPipe Tasks Vision 1.0.0, Coil 2.7.0)
- `app/build.gradle.kts` (`L1–L76`) — `com.entryway.runway`, `compileSdk 36`, `targetSdk 35`, `minSdk 26`, `versionCode 17`, `versionName 1.0.16`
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
  - `L38–L195`: `CutoutMode`, `ManualEraseStroke`, `SmartTouchStroke`, `Sam2CutoutSession` (Meta SAM 2.1 Hiera-Tiny FP16 ONNX, ARM64 CPU compatible)
  - `L205–L345`: `modelFile`, `ensureModelDownloaded`, `ensureSam21Downloaded` (4-file FP16 encoder/decoder ~77.8MB, cleans legacy INT8), shared `downloadFileWithProgress`
  - `L346–L470`: `extractForegroundCutout`, `runGoogleSubjectSegmentation`, `prepareRefineInput`
  - `L471–L760`: `runRmbgInference`, `buildCutoutBitmap`, `computeEuclideanDistanceSq` (`#FFFDF9` paper-sticker border)
  - `L880–L1240`: `applyManualEraseStrokes`, `openSam2Session`, `applyEraseStrokesToMatte`, `buildCutoutFromMatte`, `detectMultipleSubjects`

## UI & State (`ui/`)
- `ui/theme/Theme.kt` (`L1–L42`) — Editorial palette (`#FAF8F5`, `#FFFFFF`, `#C86D44`, `#EBE6DF`)
- `ui/components/OutfitImageHelper.kt` — `OutfitRecordVisual`, `CandidateVisual`, `resolveDrawableId`
- `ui/components/CutoutScanningOverlay.kt` (`L95–L315`) — `randomCutoutCaptions()` (32 shuffled Korean captions, tap-to-next) & `CutoutScanningOverlay` (360° perimeter `ic_cutout_scissors` + falling paper confetti scraps)
- `ui/components/PaperDollStand.kt` (`L1–L175`) — Zero-distortion acrylic/paper stand physics (elastic landing drop+squash, organic breathing/tilt, interactive poke wiggle + shadow)
- `ui/components/EditorialRunwayCatwalk.kt` (`L1–L455`) — Flicker-free Editorial Lookbook Runway (pre-decoded ImageBitmap cache, Dual Ping-Pong slots, steady Ken Burns + DoF blur, gyro 3-plane parallax, Rack Focus, Dolly Zoom + 3 camera pans, layered masthead, film grain, print frame & Settings-controlled shutter sound)
- `ui/components/CutoutBrushEditorModal.kt` (`L1–L640`) — Unified Galaxy Image Clipper–style SAM 2.1 editor (`+ 추가` / `- 빼기` / `지우개` / `스티커 보기` + lift spring animation)
- `ui/MainApp.kt` (`L46–L250`) — Scaffold, Galaxy system `BackHandler`, 4-tab watercolor bottom bar, top-level `CutoutBrushEditorModal` host
- `ui/MainViewModel.kt`:
  - `L81–L210`: `CutoutEditTarget`, `BatchFailureResolution`, `MainUiState`, `growthLineup`, `confirmedImportItems`
  - `L245–L445`: `selectTab`, `openCameraForDate`, Calendar month/weather/drag/undo actions
  - `L446–L625`: Camera actions + `saveCapturedPhoto`
  - `L626–L1090`: `importSinglePhotoForDate`, `openCutoutBrushEditor`, `openBatchFailureSamEditor`, `runSmartAiTouchStrokes` (SAM 2.1), `applySmartAiCutout`, `applyManualCutoutErase`
  - `L1091–L1315`: Filter-free import actions, `startBatchImport` (`processCandidateCutoutOrAsk` with SAM 2.1 failure recovery)
  - `L1316–L1520`: Runway actions, `toggleStickerBorder` / `preDownloadCutoutModel`, `checkForAppUpdate`, `downloadAndInstallUpdate`
- `ui/screens/CalendarScreen.kt`:
  - `L101–L575`: `CalendarScreen` + full-size Paper-Doll Cutout Modal (`380dp`, `ContentScale.Fit`, minimize to bottom pill)
  - `L576–L1215`: Action sheet (`꾹 눌러 AI 추가 누끼 (SAM 2.1)`), failure dialog, Year-Month picker, settings/update sheet
  - `L1231–L1370`: `CalendarDayCell` (empty & filled long-press menu + drag-drop move/swap + processing scissor spinner)
  - `L1371–L1720`: `SeasonalArtwallStage` (long-press opens Cutout Options Menu; tap cycles weather) & `WeatherParticleCanvas`
- `ui/screens/CameraScreen.kt` (`L87–L602`) — CameraX + `navigationBarsPadding`, target-date pill, guides, `380dp` `ContentScale.Fit` preview + `CutoutScanningOverlay`
- `ui/screens/ImportScreen.kt` (`L71–L875`) — Filter-free multi-photo picker with EXIF date/time, `360dp` `ContentScale.Fit` `CutoutScanningOverlay`, clickable `BatchPhase.Result` cutout cards for brush editing
- `ui/screens/RunwayScreen.kt` (`L53–L510`) — `1주 쇼` (`EditorialRunwayStage`) / `5년 성장` (`PaperDollStand`), 7 backdrops + custom backdrop, poster PNG export

## Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` — Unit tests for `classifySelected`, half-open window, date range filter & conflict separation
