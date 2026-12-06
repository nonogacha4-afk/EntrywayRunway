# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

## Build & Entry
- `gradle/libs.versions.toml` — Version catalog (AGP 8.9.1, Kotlin 2.1.20, Compose BOM 2025.05.00, CameraX 1.4.2, ONNX Runtime Android 1.21.0, Coil 2.7.0, ExifInterface 1.4.0)
- `app/build.gradle.kts` — Android application module (`com.entryway.runway`, `compileSdk 36`, `targetSdk 35`, `minSdk 26`, `versionCode 5`, `versionName 1.0.4`, `buildConfig = true`)
- `app/src/main/AndroidManifest.xml` — Permissions (`INTERNET`, `REQUEST_INSTALL_PACKAGES`, `CAMERA`, `READ_MEDIA_IMAGES`) + `FileProvider` (`@xml/file_paths`)
- `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png` — Safe-zone 432×432 Adaptive Icon from Google Flow
- `app/src/main/java/com/entryway/runway/MainActivity.kt` — Edge-to-edge host activity

## Domain, Data & Media Layer
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` — `MainTab`, `SeasonPreset` (`seasonForYearMonth` driven by `YearMonth`), `WeatherType`, `OutfitRecord`, `ImportCandidate`, `ImportWindow`, `RunwayBackdrop`
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` — Atomic JSON storage (`outfits.json` keyed by `YYYY-MM`), cutout/original local storage, `MediaStore` PNG export
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` — GitHub Releases latest checker, streaming APK downloader to `cache/updates/`, `FileProvider` package installer launcher
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` — Pure JVM date-range & half-open `[startMin, endMin)` classifier, same-day grouping, existing-date conflict & undated EXIF separation
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` — On-demand BiRefNet Lite (FP16 ONNX) downloader + ONNX Runtime 1024×1024 matting + O(W·H) exact Euclidean paper-sticker border (`#FFFDF9`)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` — `MediaStore` scan + EXIF `DateTimeOriginal` & `TAG_ORIENTATION` upright decode + `PickMultipleVisualMedia` helper

## UI & State (`ui/`)
- `ui/theme/Theme.kt` — Editorial photo-book palette (`#FAF8F5`, `#FFFFFF`, `#C86D44`, `#EBE6DF`)
- `ui/components/OutfitImageHelper.kt` — Real `File` / `Uri` / backdrop drawable renderer (`OutfitRecordVisual`, `CandidateVisual`)
- `ui/MainViewModel.kt` — Unified `StateFlow<MainUiState>` (`2026-01..2030-12` calendar, real-date presets, CameraX/BiRefNet cutout, sticker border toggle, model download progress, Runway show, `UpdateUiState`)
- `ui/MainApp.kt` — Scaffold, Galaxy system `BackHandler` navigation, 4-tab watercolor bottom navigation
- `ui/screens/CalendarScreen.kt` — `2026~2030` year-month picker, 5/6-row calendar grid, Canvas weather particles, long-press delete & drag-drop move/swap, BiRefNet cutout settings & In-App Update sheet
- `ui/screens/CameraScreen.kt` — CameraX preview + `navigationBarsPadding`, footline/centerline guides, prior-record ghost overlay, 3s timer, BiRefNet cutout + download progress
- `ui/screens/ImportScreen.kt` — Date-range sheet, time-window pill, horizontal swipeable `LazyRow`, gallery scan / photo picker, batch BiRefNet cutout + download progress & result sheet
- `ui/screens/RunwayScreen.kt` — `1주 쇼` / `5년 성장` mode, 7 backdrop switcher + Photo Picker custom backdrop, gallery poster PNG export

## Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` — Unit tests for half-open window, date range filter, conflict & undated EXIF separation
