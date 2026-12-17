# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v4.12.1`, `versionCode = 55`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v4.12.1` / `versionCode 55`)
- `app/src/main/AndroidManifest.xml` — `largeHeap`, ML Kit metadata, FileProvider
- `scripts/update-map.ps1` — Automatic Kotlin symbol & line-number indexer
- `app/src/main/res/drawable-nodpi/` — Google Flow art assets (`ic_launcher_foreground.png`, `ic_cutout_scissors.png`, `ic_settings_gear.png`)
- `app/src/main/java/com/entryway/runway/MainActivity.kt` (20 L) - MainActivity(L10), onCreate(L11)

## Data, Domain & AI Media Engine
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` (163 L) - ReleaseInfo(L14), AppUpdater(L22), checkLatestRelease(L27), downloadApk(L87), launchApkInstaller(L134), extractSemver(L148), compareSemver(L153)
- `app/src/main/java/com/entryway/runway/data/CalendarThemeModels.kt` (586 L) - MotionCadence(L3), StageCompositionMeta(L14), CalendarThemePalette(L32), MultiplaneDioramaSpec(L50), CalendarThemeSpec(L61), findCalendarTheme(L585)
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` (223 L) - MainTab(L6), SeasonId(L13), WeatherType(L20), SeasonPreset(L27), seasonForYearMonth(L38), StageViewMode(L59), SaveType(L65), OutfitRecord(L70), ImportDatePreset(L82), ImportWindow(L90), ImportCandidate(L103), RunwayMode(L114), RunwayTransitionStyle(L119), RunwayPeriod(L125), MagazineEdition(L131), RunwayLookItem(L178), BackdropVisual(L183), RunwayBackdrop(L189)
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` (147 L) - OutfitRepository(L16), loadRecordsByMonth(L26), persistAll(L80), saveOriginalBitmap(L105), saveCutoutBitmap(L113), saveBitmapToGallery(L121)
- `app/src/main/java/com/entryway/runway/domain/DioramaMath.kt` (37 L) - DioramaMath(L7), lerpFloat(L14), computePanoramaSize(L17), computeMaxLayerShiftPx(L23), computePanBasePx(L26), computeL4DropPx(L35)
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` (212 L) - SameDayGroup(L7), ExistingDateConflict(L14), UndatedItem(L22), ClassifiedImportResult(L27), ImportClassifier(L35), isInDateRange(L37), isInTimeWindow(L45), classify(L50), classifySelected(L141)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` (149 L) - GalleryScanResult(L19), GalleryScanner(L24), scanRecentPhotos(L28), candidateFromUri(L59), loadBitmapFromUri(L91)
- `app/src/main/java/com/entryway/runway/media/LocationWeatherService.kt` (139 L) - LocationWeatherInfo(L21), LocationWeatherService(L28), resolveForDate(L32)
- `app/src/main/java/com/entryway/runway/media/MonthlyPosterExporter.kt` (404 L) - MonthlyPosterExporter(L30), renderMonthlyPosterBitmap(L32)
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` (1501 L) - CutoutMode(L37), ManualEraseStroke(L43), SmartStrokeMode(L48), SmartTouchStroke(L53), DetectedSubjectItem(L58), Sam2CutoutSession(L82), segmentPoints(L95), close(L205), SubjectCutoutEngine(L216), modelFile(L254), biRefNetModelFile(L257), isModelDownloaded(L260), isBiRefNetDownloaded(L265), isModelDownloadedForMode(L270), ensureModelDownloaded(L276), ensureBiRefNetDownloaded(L291), ensureSam21Downloaded(L306), extractForegroundCutout(L423), applyManualEraseStrokes(L1126), openSam2Session(L1235), applyEraseStrokesToMatte(L1337), buildCutoutFromMatte(L1382), detectMultipleSubjects(L1405), buildCutoutFromSelectedSubjects(L1459)
- `app/src/main/java/com/entryway/runway/media/ThemeCutoutStylizer.kt` (386 L) - ThemeCutoutStylizer(L21), stylize(L53), close(L383)

## UI, Components & Screens
- `app/src/main/java/com/entryway/runway/ui/theme/Theme.kt` (42 L) - AppColors(L8), EntrywayRunwayTheme(L37)
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (285 L) - MainApp(L48)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (2355 L) - BatchSavedItem(L74), BatchPhase(L80), CutoutEditTarget(L100), BatchFailureResolution(L109), UpdateUiState(L124), CalendarBgMode(L134), MainUiState(L139), allChronologicalLooks(L232), runwayShowItems(L239), growthLineup(L251), confirmedImportItems(L267), MainViewModel(L288), selectTab(L352), openCameraForDate(L367), stepMonth(L384), selectYearMonth(L406), cycleWeather(L427), setStageMode(L452), selectDay(L456), toggleStageCutoutStyle(L471), refreshCalendarSelectedDayWeather(L512), requestDeleteDay(L556), dismissDeleteModal(L562), confirmDeletePendingDay(L566), deleteDayWithUndo(L572), moveOrSwapDay(L601), undoCalendarAction(L645), toggleGhost(L675), toggleGuides(L676), setGhostAlpha(L677), toggleTimer(L678), onPhotoCaptured(L680), dismissCapturePreview(L686), saveCapturedPhoto(L692), importSinglePhotoForDate(L848), confirmBgCutoutSaveOriginal(L937), dismissBgCutoutFailure(L968), minimizeBgCutoutModal(L979), refineExistingCutout(L983), openCutoutBrushEditor(L1066), openBatchFailureSamEditor(L1110), dismissCutoutBrushEditor(L1147), prepareSmartAiSession(L1167), runSmartAiTouchStrokes(L1210), applySmartAiCutout(L1260), applyManualCutoutErase(L1302), onCleared(L1395), refreshGalleryCandidates(L1409), addPickedPhotoUris(L1423), applyDateRange(L1436), cycleImportWindow(L1447), toggleCandidateSelection(L1453), chooseSameDayOption(L1461), clearImportCandidates(L1468), setConflictReplace(L1480), toggleUndatedAssign(L1488), toggleOutOfWindowExpanded(L1497), startBatchImport(L1501), resolveBatchFailure(L1612), closeBatchResultAndGoToCalendar(L1618), setRunwayMode(L1627), openCalendarDate(L1631), toggleRunwayBeforeAfterMonochrome(L1651), openLookbookCoverModal(L1655), dismissLookbookCoverModal(L1659), selectRunwayEdition(L1663), selectRunwayBackdrop(L1675), toggleRunwayAutoRotateBackdrop(L1686), setRunwayBackdropBlur(L1696), setRunwayPeriod(L1700), setCustomBackdropUri(L1704), enrichMissingRunwayMetadata(L1714), saveRunwayStagePoster(L1778), exportAndShareMonthlyPoster(L1793), exportStageSnapshot(L1827), setCalendarBgMode(L2204), selectCalendarTheme(L2215), setCutoutMode(L2233), toggleStickerBorder(L2244), toggleRunwayShutterSound(L2248), preDownloadCutoutModel(L2252), checkForAppUpdate(L2288), downloadAndInstallUpdate(L2310)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (856 L) - CutoutBrushEditorModal(L99)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (329 L) - randomCutoutCaptions(L90), CutoutScanningOverlay(L113)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (1029 L) - EditorialBackdropRenderer(L188), EditorialRunwayStage(L255), triggerPoke(L500)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (218 L) - PaperDollStand(L53), triggerPoke(L144)
- `app/src/main/java/com/entryway/runway/ui/components/TiltParallaxSensor.kt` (99 L) - rememberTiltParallax(L26)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarDayCell.kt` (302 L) - DayCellParams(L58), CalendarDayCell(L76)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarDioramaStage.kt` (1539 L) - ArtwallStageParams(L107), SeasonalArtwallStage(L128)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarModals.kt` (358 L) - CalendarDeleteConfirmDialog(L43), CalendarDayActionOverlay(L87), CalendarBgCutoutFailedDialog(L218), CalendarMonthPickerOverlay(L262)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarSettingsSheet.kt` (512 L) - CalendarSettingsSheet(L45)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarThemeUi.kt` (50 L) - CalendarUiColors(L10)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (1279 L) - CalendarScreen(L115)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (1955 L) - RunwayScreen(L141)

## Unit Tests
- `app/src/test/java/com/entryway/runway/DioramaMathTest.kt` (64 L) - DioramaMathTest(L9), lerpFloat_returnsEndpointsAndMidpoint(L12), computePanoramaSize_handlesSquareAndWideAspects(L19), computeMaxLayerShiftPx_neverNegativeAndWideIsOver2xSquare(L36), computePanBasePx_clampsInputAndPreservesZeroEdgeGapInvariant(L46), computeL4DropPx_clampsFractionToZeroAndPointOneEight(L59)
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
