# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

## Build & Entry
- `gradle/libs.versions.toml` — Version catalog (AGP 8.9.1, Kotlin 2.1.20, Compose BOM 2025.05.00, CameraX 1.4.2, ML Kit Subject Segmentation 16.0.0-beta1, Coil 2.7.0, ExifInterface 1.4.0)
- `app/build.gradle.kts` — Android application module (`com.entryway.runway`, `compileSdk 36`, `targetSdk 35`, `minSdk 26`, `versionName 1.0.1`)
- `app/src/main/AndroidManifest.xml` — Least-privilege permissions (`CAMERA`, `READ_MEDIA_IMAGES`, legacy `READ_EXTERNAL_STORAGE`) + ML Kit `subject_segment` metadata
- `app/src/main/java/com/entryway/runway/MainActivity.kt` — Edge-to-edge host activity

## Domain, Data & Media Layer
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` — `MainTab`, `SeasonPreset` (`seasonForYearMonth` driven by `YearMonth`), `WeatherType`, `OutfitRecord`, `ImportCandidate`, `ImportWindow`, `RunwayBackdrop`
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` — Pure JVM date-range & half-open `[startMin, endMin)` classifier, same-day grouping, existing-date conflict & undated EXIF separation
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` — Atomic JSON storage (`outfits.json` keyed by `YYYY-MM`, auto-cleaning legacy sample entries), cutout/original local storage, `MediaStore` PNG export
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` — On-device ML Kit Subject Segmentation + transparent bounds trim (no silent fallback on failure)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` — `MediaStore` scan + strict EXIF `DateTimeOriginal` reader + `PickMultipleVisualMedia` URI conversion

## UI & State (`ui/`)
- `ui/theme/Theme.kt` — Editorial photo-book palette (`#FAF8F5`, `#FFFFFF`, `#C86D44`, `#EBE6DF`)
- `ui/components/OutfitImageHelper.kt` — Real `File` / `Uri` / backdrop drawable renderer (`OutfitRecordVisual`, `CandidateVisual`)
- `ui/MainViewModel.kt` — Unified `StateFlow<MainUiState>` driven by `LocalDate.now()` / `YearMonth.now()`, batch ML Kit cutout orchestration
- `ui/MainApp.kt` — Scaffold & 4-tab watercolor bottom navigation
- `ui/screens/CalendarScreen.kt` — Real-month seasonal entryway stage, Canvas weather particles, long-press delete & drag-and-drop move/swap with 4s Undo toast, clean empty states
- `ui/screens/CameraScreen.kt` — CameraX preview, footline/centerline guides, prior-record ghost overlay, 3s timer, shutter confirm + ML Kit cutout
- `ui/screens/ImportScreen.kt` — Date-range sheet (`최근 7일` default from today), time-window pill, horizontal swipeable `LazyRow`, gallery scan / photo picker, batch ML Kit cutout & result sheet
- `ui/screens/RunwayScreen.kt` — `1주 쇼` / `5년 성장` mode, 7 backdrop switcher + Photo Picker custom backdrop, gallery poster PNG export

## Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` — Unit tests for half-open window, date range filter, conflict & undated EXIF separation
