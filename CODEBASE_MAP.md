# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v2.0.0`, `versionCode = 32`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v2.0.0` / `versionCode 32`)
- `app/src/main/AndroidManifest.xml` — `largeHeap`, ML Kit metadata, FileProvider
- `scripts/update-map.ps1` — Automatic Kotlin symbol & line-number indexer
- `app/src/main/res/drawable-nodpi/` — Google Flow art assets (`ic_launcher_foreground.png`, `ic_cutout_scissors.png`, `ic_settings_gear.png`)
- `app/src/main/java/com/entryway/runway/MainActivity.kt` (20 L) - MainActivity(L10), onCreate(L11)

## Data, Domain & AI Media Engine
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` (163 L) - ReleaseInfo(L14), AppUpdater(L22), checkLatestRelease(L27), downloadApk(L87), launchApkInstaller(L134), extractSemver(L148), compareSemver(L153)
- `app/src/main/java/com/entryway/runway/data/CalendarThemeModels.kt` (474 L) - MotionCadence(L3), StageCompositionMeta(L14), CalendarThemePalette(L32), CalendarThemeSpec(L50), findCalendarTheme(L473)
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` (223 L) - MainTab(L6), SeasonId(L13), WeatherType(L20), SeasonPreset(L27), seasonForYearMonth(L38), StageViewMode(L59), SaveType(L65), OutfitRecord(L70), ImportDatePreset(L82), ImportWindow(L90), ImportCandidate(L103), RunwayMode(L114), RunwayTransitionStyle(L119), RunwayPeriod(L125), MagazineEdition(L131), RunwayLookItem(L178), BackdropVisual(L183), RunwayBackdrop(L189)
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` (147 L) - OutfitRepository(L16), loadRecordsByMonth(L26), persistAll(L80), saveOriginalBitmap(L105), saveCutoutBitmap(L113), saveBitmapToGallery(L121)
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` (212 L) - SameDayGroup(L7), ExistingDateConflict(L14), UndatedItem(L22), ClassifiedImportResult(L27), ImportClassifier(L35), isInDateRange(L37), isInTimeWindow(L45), classify(L50), classifySelected(L141)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` (149 L) - GalleryScanResult(L19), GalleryScanner(L24), scanRecentPhotos(L28), candidateFromUri(L59), loadBitmapFromUri(L91)
- `app/src/main/java/com/entryway/runway/media/LocationWeatherService.kt` (139 L) - LocationWeatherInfo(L21), LocationWeatherService(L28), resolveForDate(L32)
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` (1501 L) - CutoutMode(L37), ManualEraseStroke(L43), SmartStrokeMode(L48), SmartTouchStroke(L53), DetectedSubjectItem(L58), Sam2CutoutSession(L82), segmentPoints(L95), close(L205), SubjectCutoutEngine(L216), modelFile(L254), biRefNetModelFile(L257), isModelDownloaded(L260), isBiRefNetDownloaded(L265), isModelDownloadedForMode(L270), ensureModelDownloaded(L276), ensureBiRefNetDownloaded(L291), ensureSam21Downloaded(L306), extractForegroundCutout(L423), applyManualEraseStrokes(L1126), openSam2Session(L1235), applyEraseStrokesToMatte(L1337), buildCutoutFromMatte(L1382), detectMultipleSubjects(L1405), buildCutoutFromSelectedSubjects(L1459)
- `app/src/main/java/com/entryway/runway/media/ThemeCutoutStylizer.kt` (386 L) - ThemeCutoutStylizer(L21), stylize(L53), close(L383)

## UI, Components & Screens
- `app/src/main/java/com/entryway/runway/ui/theme/Theme.kt` (42 L) - AppColors(L8), EntrywayRunwayTheme(L37)
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (281 L) - MainApp(L48)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (2228 L) - BatchSavedItem(L72), BatchPhase(L78), CutoutEditTarget(L98), BatchFailureResolution(L107), UpdateUiState(L122), MainUiState(L132), allChronologicalLooks(L223), runwayShowItems(L230), growthLineup(L242), confirmedImportItems(L258), MainViewModel(L279), selectTab(L333), openCameraForDate(L348), stepMonth(L365), selectYearMonth(L385), cycleWeather(L404), setStageMode(L412), selectDay(L416), toggleStageCutoutStyle(L430), refreshCalendarSelectedDayWeather(L471), requestDeleteDay(L515), dismissDeleteModal(L521), confirmDeletePendingDay(L525), deleteDayWithUndo(L531), moveOrSwapDay(L560), undoCalendarAction(L604), toggleGhost(L634), toggleGuides(L635), setGhostAlpha(L636), toggleTimer(L637), onPhotoCaptured(L639), dismissCapturePreview(L645), saveCapturedPhoto(L651), importSinglePhotoForDate(L807), confirmBgCutoutSaveOriginal(L896), dismissBgCutoutFailure(L927), minimizeBgCutoutModal(L938), refineExistingCutout(L942), openCutoutBrushEditor(L1025), openBatchFailureSamEditor(L1069), dismissCutoutBrushEditor(L1106), prepareSmartAiSession(L1126), runSmartAiTouchStrokes(L1169), applySmartAiCutout(L1219), applyManualCutoutErase(L1261), onCleared(L1354), refreshGalleryCandidates(L1368), addPickedPhotoUris(L1382), applyDateRange(L1395), cycleImportWindow(L1406), toggleCandidateSelection(L1412), chooseSameDayOption(L1420), clearImportCandidates(L1427), setConflictReplace(L1439), toggleUndatedAssign(L1447), toggleOutOfWindowExpanded(L1456), startBatchImport(L1460), resolveBatchFailure(L1571), closeBatchResultAndGoToCalendar(L1577), setRunwayMode(L1586), openCalendarDate(L1590), toggleRunwayBeforeAfterMonochrome(L1610), openLookbookCoverModal(L1614), dismissLookbookCoverModal(L1618), selectRunwayEdition(L1622), selectRunwayBackdrop(L1634), toggleRunwayAutoRotateBackdrop(L1645), setRunwayBackdropBlur(L1655), setRunwayPeriod(L1659), setCustomBackdropUri(L1663), enrichMissingRunwayMetadata(L1673), saveRunwayStagePoster(L1737), setCutoutMode(L2106), toggleStickerBorder(L2117), toggleRunwayShutterSound(L2121), preDownloadCutoutModel(L2125), checkForAppUpdate(L2161), downloadAndInstallUpdate(L2183)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (856 L) - CutoutBrushEditorModal(L99)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (329 L) - randomCutoutCaptions(L90), CutoutScanningOverlay(L113)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (1029 L) - EditorialBackdropRenderer(L188), EditorialRunwayStage(L255), triggerPoke(L500)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (218 L) - PaperDollStand(L53), triggerPoke(L144)
- `app/src/main/java/com/entryway/runway/ui/components/TiltParallaxSensor.kt` (97 L) - rememberTiltParallax(L26)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (2534 L) - CalendarScreen(L173)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (1955 L) - RunwayScreen(L141)

## Unit Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
