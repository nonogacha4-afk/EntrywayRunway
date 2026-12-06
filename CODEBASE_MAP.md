# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

## Build & Entry
- `gradle/libs.versions.toml` — Version catalog (AGP 8.9.1, Kotlin 2.1.20, Compose BOM 2025.05.00, CameraX 1.4.2, ONNX Runtime Android 1.21.0, Coil 2.7.0, ExifInterface 1.4.0)
- `app/build.gradle.kts` — Android application module (`com.entryway.runway`, `compileSdk 36`, `targetSdk 35`, `minSdk 26`, `versionCode 6`, `versionName 1.0.5`, `buildConfig = true`)
- `app/src/main/AndroidManifest.xml` — Permissions (`INTERNET`, `REQUEST_INSTALL_PACKAGES`, `CAMERA`, `READ_MEDIA_IMAGES`) + `FileProvider` (`@xml/file_paths`)
- `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png` — Safe-zone 432×432 Adaptive Icon from Google Flow
- `app/src/main/java/com/entryway/runway/MainActivity.kt` — Edge-to-edge host activity

## Domain, Data & Media Layer
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` — `MainTab`, `SeasonPreset` (`seasonForYearMonth` driven by `YearMonth`), `WeatherType`, `OutfitRecord`, `ImportCandidate`, `ImportWindow`, `RunwayBackdrop`
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` — Atomic JSON storage (`outfits.json` keyed by `YYYY-MM`), cutout/original local storage, `MediaStore` PNG export
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` — GitHub Releases latest checker, streaming APK downloader to `cache/updates/`, `FileProvider` package installer launcher
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` — Pure JVM `classifySelected` (filter-free selected photos with cross-month conflict & undated EXIF separation) + legacy `classify`
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` — On-demand BiRefNet Lite (FP16 ONNX) downloader + ONNX Runtime 1024×1024 matting + O(W·H) exact Euclidean paper-sticker border (`#FFFDF9`)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` — `MediaStore` scan + EXIF `DateTimeOriginal` (`yyyy.MM.dd`) & `TAG_ORIENTATION` upright decode + `PickMultipleVisualMedia` helper

## UI & State (`ui/`)
- `ui/theme/Theme.kt` — Editorial photo-book palette (`#FAF8F5`, `#FFFFFF`, `#C86D44`, `#EBE6DF`)
- `ui/components/OutfitImageHelper.kt` — Real `File` / `Uri` / backdrop drawable renderer (`OutfitRecordVisual`, `CandidateVisual`)
- `ui/components/CutoutScanningOverlay.kt` — Elevator-mirror animated laser scan + dashed scissor outline + rotating Korean cutout captions
- `ui/MainViewModel.kt` — Unified `StateFlow<MainUiState>` (`2026-01..2030-12` calendar, background cutout on Calendar, target-date camera capture, filter-free import, BiRefNet cutout, sticker border toggle, Runway show, `UpdateUiState`)
- `ui/MainApp.kt` — Scaffold, Galaxy system `BackHandler` navigation, 4-tab watercolor bottom navigation
- `ui/screens/CalendarScreen.kt` — `2026~2030` year-month picker, 5/6-row grid, long-press action menu (gallery cutout / target-date camera / delete) + drag-drop move/swap, live background cutout slot & progress pill, BiRefNet cutout settings & In-App Update sheet
- `ui/screens/CameraScreen.kt` — CameraX preview + `navigationBarsPadding`, optional target-date capture badge, guides, ghost overlay, 3s timer, `CutoutScanningOverlay`
- `ui/screens/ImportScreen.kt` — Filter-free multi-photo picker displaying EXIF date & time directly, same-day & cross-month conflict review, batch BiRefNet cutout with `CutoutScanningOverlay` & result sheet
- `ui/screens/RunwayScreen.kt` — `1주 쇼` / `5년 성장` mode, 7 backdrop switcher + Photo Picker custom backdrop, gallery poster PNG export

## Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` — Unit tests for filter-free `classifySelected`, half-open window, date range filter, conflict & undated EXIF separation
