# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Token-Efficient Line-Indexed Navigation Map (`v1.0.11`). Read this map first and `read_file` only exact target line ranges.

## Build & Manifest
- `gradle/libs.versions.toml` — Version catalog (AGP 8.9.1, Kotlin 2.1.20, Compose BOM 2025.05.00, CameraX 1.4.2, ONNX Runtime 1.21.0, ML Kit Subject Segmentation 16.0.0-beta1, MediaPipe Tasks Vision 1.0.0, Coil 2.7.0)
- `app/build.gradle.kts` (`L1–L76`) — `com.entryway.runway`, `compileSdk 36`, `targetSdk 35`, `minSdk 26`, `versionCode 12`, `versionName 1.0.11`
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
  - `L38–L165`: `CutoutMode`, `ManualEraseStroke`, `SmartTouchStroke`, `DetectedSubjectItem`, `InteractiveCutoutSession` (MediaPipe MagicTouch)
  - `L175–L310`: `modelFile`, `interactiveModelFile`, shared `downloadFileWithProgress` (RMBG-1.4 INT8 `42.3MB` + MagicTouch `~29MB`)
  - `L311–L420`: `extractForegroundCutout`, `runGoogleSubjectSegmentation` (ModuleInstall + `foregroundConfidenceMask`), `prepareRefineInput`
  - `L421–L700`: `runRmbgInference`, `buildCutoutBitmap`, `computeEuclideanDistanceSq` (`#FFFDF9` paper-sticker border)
  - `L800–L1050`: `applyManualEraseStrokes`, `openInteractiveSession`, `buildCutoutFromMatte`, `detectMultipleSubjects` (ML Kit `enableMultipleSubjects`), `buildCutoutFromSelectedSubjects`

## UI & State (`ui/`)
- `ui/theme/Theme.kt` (`L1–L42`) — Editorial palette (`#FAF8F5`, `#FFFFFF`, `#C86D44`, `#EBE6DF`)
- `ui/components/OutfitImageHelper.kt` — `OutfitRecordVisual`, `CandidateVisual`, `resolveDrawableId`
- `ui/components/CutoutScanningOverlay.kt` (`L95–L315`) — `randomCutoutCaptions()` (32 shuffled Korean captions, tap-to-next) & `CutoutScanningOverlay` (360° perimeter `ic_cutout_scissors` + falling paper confetti scraps)
- `ui/components/CutoutBrushEditorModal.kt` (`L1–L600`) — 3-tab Smart Cutout Editor (`AI 터치` MagicTouch `+`/`-` with pre-warm + inline errors, `피사체 선택` ML Kit multi-subject, `직접 지우기` manual brush)
- `ui/MainApp.kt` (`L46–L255`) — Scaffold, Galaxy system `BackHandler`, 4-tab watercolor bottom bar, top-level `CutoutBrushEditorModal` host
- `ui/MainViewModel.kt`:
  - `L81–L210`: `CutoutEditTarget`, `MainUiState` (includes AI touch matte & multi-subject state), `growthLineup`, `confirmedImportItems`
  - `L245–L445`: `selectTab`, `openCameraForDate`, Calendar month/weather/drag/undo actions
  - `L446–L625`: Camera actions + `saveCapturedPhoto`
  - `L626–L1055`: `importSinglePhotoForDate`, `minimizeBgCutoutModal`, `openCutoutBrushEditor`, `runSmartAiTouchStrokes`, `applySmartAiCutout`, `detectSubjectsForEditor`, `applySelectedSubjectsCutout`, `applyManualCutoutErase`
  - `L1056–L1280`: Filter-free import actions, `clearImportCandidates`, `setConflictReplace`, `startBatchImport`
  - `L1281–L1480`: Runway actions, `toggleStickerBorder` / `preDownloadCutoutModel`, `checkForAppUpdate`, `downloadAndInstallUpdate`
- `ui/screens/CalendarScreen.kt`:
  - `L101–L575`: `CalendarScreen` + full-size Paper-Doll Cutout Modal (`380dp`, `ContentScale.Fit`, minimize to bottom pill)
  - `L576–L1215`: Action sheet (`AI 스마트 추가 누끼 (터치 · 피사체 선택)`), failure dialog, Year-Month picker, settings/update sheet
  - `L1231–L1370`: `CalendarDayCell` (empty & filled long-press menu + drag-drop move/swap + processing scissor spinner)
  - `L1371–L1720`: `SeasonalArtwallStage` (long-press opens Cutout Options Menu; tap cycles weather) & `WeatherParticleCanvas`
- `ui/screens/CameraScreen.kt` (`L87–L602`) — CameraX + `navigationBarsPadding`, target-date pill, guides, `380dp` `ContentScale.Fit` preview + `CutoutScanningOverlay`
- `ui/screens/ImportScreen.kt` (`L71–L875`) — Filter-free multi-photo picker with EXIF date/time, `360dp` `ContentScale.Fit` `CutoutScanningOverlay`, clickable `BatchPhase.Result` cutout cards for brush editing
- `ui/screens/RunwayScreen.kt` (`L53–L510`) — `1주 쇼` / `5년 성장`, 7 backdrops + custom backdrop, poster PNG export

## Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` — Unit tests for `classifySelected`, half-open window, date range filter & conflict separation
