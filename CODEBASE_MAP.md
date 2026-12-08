# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v1.3.1`, `versionCode = 23`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v1.3.1` / `versionCode 23`)
- `app/src/main/AndroidManifest.xml` — `largeHeap`, ML Kit metadata, FileProvider
- `scripts/update-map.ps1` — Automatic Kotlin symbol & line-number indexer
- `app/src/main/res/drawable-nodpi/` — Google Flow art assets (`ic_launcher_foreground.png`, `ic_cutout_scissors.png`, `ic_settings_gear.png`)
- `app/src/main/java/com/entryway/runway/MainActivity.kt` (20 L) - MainActivity(L10), onCreate(L11)

## Data, Domain & AI Media Engine
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` (163 L) - ReleaseInfo(L14), AppUpdater(L22), checkLatestRelease(L27), downloadApk(L87), launchApkInstaller(L134), extractSemver(L148), compareSemver(L153)
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` (223 L) - MainTab(L6), SeasonId(L13), WeatherType(L20), SeasonPreset(L27), seasonForYearMonth(L38), StageViewMode(L59), SaveType(L65), OutfitRecord(L70), ImportDatePreset(L82), ImportWindow(L90), ImportCandidate(L103), RunwayMode(L114), RunwayTransitionStyle(L119), RunwayPeriod(L125), MagazineEdition(L131), RunwayLookItem(L178), BackdropVisual(L183), RunwayBackdrop(L189)
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` (147 L) - OutfitRepository(L16), loadRecordsByMonth(L26), persistAll(L80), saveOriginalBitmap(L105), saveCutoutBitmap(L113), saveBitmapToGallery(L121)
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` (212 L) - SameDayGroup(L7), ExistingDateConflict(L14), UndatedItem(L22), ClassifiedImportResult(L27), ImportClassifier(L35), isInDateRange(L37), isInTimeWindow(L45), classify(L50), classifySelected(L141)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` (149 L) - GalleryScanResult(L19), GalleryScanner(L24), scanRecentPhotos(L28), candidateFromUri(L59), loadBitmapFromUri(L91)
- `app/src/main/java/com/entryway/runway/media/LocationWeatherService.kt` (139 L) - LocationWeatherInfo(L21), LocationWeatherService(L28), resolveForDate(L32)
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` (1326 L) - CutoutMode(L37), ManualEraseStroke(L42), SmartStrokeMode(L47), SmartTouchStroke(L52), DetectedSubjectItem(L57), Sam2CutoutSession(L81), segmentPoints(L94), close(L204), SubjectCutoutEngine(L214), modelFile(L248), isModelDownloaded(L251), ensureModelDownloaded(L256), ensureSam21Downloaded(L276), extractForegroundCutout(L393), applyManualEraseStrokes(L951), openSam2Session(L1060), applyEraseStrokesToMatte(L1162), buildCutoutFromMatte(L1207), detectMultipleSubjects(L1230), buildCutoutFromSelectedSubjects(L1284)

## UI, Components & Screens
- `app/src/main/java/com/entryway/runway/ui/theme/Theme.kt` (42 L) - AppColors(L8), EntrywayRunwayTheme(L37)
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (264 L) - MainApp(L48)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (2136 L) - BatchSavedItem(L68), BatchPhase(L74), CutoutEditTarget(L94), BatchFailureResolution(L103), UpdateUiState(L118), MainUiState(L128), allChronologicalLooks(L214), runwayShowItems(L221), growthLineup(L233), confirmedImportItems(L249), MainViewModel(L270), selectTab(L318), openCameraForDate(L333), stepMonth(L350), selectYearMonth(L366), cycleWeather(L381), setStageMode(L389), selectDay(L393), refreshCalendarSelectedDayWeather(L398), requestDeleteDay(L442), dismissDeleteModal(L448), confirmDeletePendingDay(L452), deleteDayWithUndo(L458), moveOrSwapDay(L487), undoCalendarAction(L531), toggleGhost(L561), toggleGuides(L562), setGhostAlpha(L563), toggleTimer(L564), onPhotoCaptured(L566), dismissCapturePreview(L572), saveCapturedPhoto(L578), importSinglePhotoForDate(L734), confirmBgCutoutSaveOriginal(L823), dismissBgCutoutFailure(L854), minimizeBgCutoutModal(L865), refineExistingCutout(L869), openCutoutBrushEditor(L952), openBatchFailureSamEditor(L996), dismissCutoutBrushEditor(L1033), prepareSmartAiSession(L1053), runSmartAiTouchStrokes(L1096), applySmartAiCutout(L1146), applyManualCutoutErase(L1188), onCleared(L1281), refreshGalleryCandidates(L1293), addPickedPhotoUris(L1307), applyDateRange(L1320), cycleImportWindow(L1331), toggleCandidateSelection(L1337), chooseSameDayOption(L1345), clearImportCandidates(L1352), setConflictReplace(L1364), toggleUndatedAssign(L1372), toggleOutOfWindowExpanded(L1381), startBatchImport(L1385), resolveBatchFailure(L1496), closeBatchResultAndGoToCalendar(L1502), setRunwayMode(L1511), openCalendarDate(L1515), toggleRunwayBeforeAfterMonochrome(L1530), openLookbookCoverModal(L1534), dismissLookbookCoverModal(L1538), selectRunwayEdition(L1542), selectRunwayBackdrop(L1554), toggleRunwayAutoRotateBackdrop(L1565), setRunwayBackdropBlur(L1575), setRunwayPeriod(L1579), setCustomBackdropUri(L1583), enrichMissingRunwayMetadata(L1593), saveRunwayStagePoster(L1657), setCutoutMode(L2026), toggleStickerBorder(L2030), toggleRunwayShutterSound(L2034), preDownloadCutoutModel(L2038), checkForAppUpdate(L2069), downloadAndInstallUpdate(L2091)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (856 L) - CutoutBrushEditorModal(L99)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (329 L) - randomCutoutCaptions(L90), CutoutScanningOverlay(L113)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (1029 L) - EditorialBackdropRenderer(L188), EditorialRunwayStage(L255), triggerPoke(L500)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (190 L) - PaperDollStand(L49), triggerPoke(L128)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (1960 L) - CalendarScreen(L131)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (1955 L) - RunwayScreen(L141)

## Unit Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
