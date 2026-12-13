# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v4.1.1`, `versionCode = 38`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v4.1.1` / `versionCode 38`)
- `app/src/main/AndroidManifest.xml` — `largeHeap`, ML Kit metadata, FileProvider
- `scripts/update-map.ps1` — Automatic Kotlin symbol & line-number indexer
- `app/src/main/res/drawable-nodpi/` — Google Flow art assets (`ic_launcher_foreground.png`, `ic_cutout_scissors.png`, `ic_settings_gear.png`)
- `app/src/main/java/com/entryway/runway/MainActivity.kt` (20 L) - MainActivity(L10), onCreate(L11)

## Data, Domain & AI Media Engine
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` (163 L) - ReleaseInfo(L14), AppUpdater(L22), checkLatestRelease(L27), downloadApk(L87), launchApkInstaller(L134), extractSemver(L148), compareSemver(L153)
- `app/src/main/java/com/entryway/runway/data/CalendarThemeModels.kt` (533 L) - MotionCadence(L3), StageCompositionMeta(L14), CalendarThemePalette(L32), MultiplaneDioramaSpec(L50), CalendarThemeSpec(L59), findCalendarTheme(L532)
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` (223 L) - MainTab(L6), SeasonId(L13), WeatherType(L20), SeasonPreset(L27), seasonForYearMonth(L38), StageViewMode(L59), SaveType(L65), OutfitRecord(L70), ImportDatePreset(L82), ImportWindow(L90), ImportCandidate(L103), RunwayMode(L114), RunwayTransitionStyle(L119), RunwayPeriod(L125), MagazineEdition(L131), RunwayLookItem(L178), BackdropVisual(L183), RunwayBackdrop(L189)
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` (147 L) - OutfitRepository(L16), loadRecordsByMonth(L26), persistAll(L80), saveOriginalBitmap(L105), saveCutoutBitmap(L113), saveBitmapToGallery(L121)
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` (212 L) - SameDayGroup(L7), ExistingDateConflict(L14), UndatedItem(L22), ClassifiedImportResult(L27), ImportClassifier(L35), isInDateRange(L37), isInTimeWindow(L45), classify(L50), classifySelected(L141)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` (149 L) - GalleryScanResult(L19), GalleryScanner(L24), scanRecentPhotos(L28), candidateFromUri(L59), loadBitmapFromUri(L91)
- `app/src/main/java/com/entryway/runway/media/LocationWeatherService.kt` (139 L) - LocationWeatherInfo(L21), LocationWeatherService(L28), resolveForDate(L32)
- `app/src/main/java/com/entryway/runway/media/MonthlyPosterExporter.kt` (404 L) - MonthlyPosterExporter(L30), renderMonthlyPosterBitmap(L32)
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` (1501 L) - CutoutMode(L37), ManualEraseStroke(L43), SmartStrokeMode(L48), SmartTouchStroke(L53), DetectedSubjectItem(L58), Sam2CutoutSession(L82), segmentPoints(L95), close(L205), SubjectCutoutEngine(L216), modelFile(L254), biRefNetModelFile(L257), isModelDownloaded(L260), isBiRefNetDownloaded(L265), isModelDownloadedForMode(L270), ensureModelDownloaded(L276), ensureBiRefNetDownloaded(L291), ensureSam21Downloaded(L306), extractForegroundCutout(L423), applyManualEraseStrokes(L1126), openSam2Session(L1235), applyEraseStrokesToMatte(L1337), buildCutoutFromMatte(L1382), detectMultipleSubjects(L1405), buildCutoutFromSelectedSubjects(L1459)
- `app/src/main/java/com/entryway/runway/media/ThemeCutoutStylizer.kt` (386 L) - ThemeCutoutStylizer(L21), stylize(L53), close(L383)

## UI, Components & Screens
- `app/src/main/java/com/entryway/runway/ui/theme/Theme.kt` (42 L) - AppColors(L8), EntrywayRunwayTheme(L37)
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (282 L) - MainApp(L48)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (2265 L) - BatchSavedItem(L73), BatchPhase(L79), CutoutEditTarget(L99), BatchFailureResolution(L108), UpdateUiState(L123), MainUiState(L133), allChronologicalLooks(L224), runwayShowItems(L231), growthLineup(L243), confirmedImportItems(L259), MainViewModel(L280), selectTab(L334), openCameraForDate(L349), stepMonth(L366), selectYearMonth(L387), cycleWeather(L407), setStageMode(L415), selectDay(L419), toggleStageCutoutStyle(L433), refreshCalendarSelectedDayWeather(L474), requestDeleteDay(L518), dismissDeleteModal(L524), confirmDeletePendingDay(L528), deleteDayWithUndo(L534), moveOrSwapDay(L563), undoCalendarAction(L607), toggleGhost(L637), toggleGuides(L638), setGhostAlpha(L639), toggleTimer(L640), onPhotoCaptured(L642), dismissCapturePreview(L648), saveCapturedPhoto(L654), importSinglePhotoForDate(L810), confirmBgCutoutSaveOriginal(L899), dismissBgCutoutFailure(L930), minimizeBgCutoutModal(L941), refineExistingCutout(L945), openCutoutBrushEditor(L1028), openBatchFailureSamEditor(L1072), dismissCutoutBrushEditor(L1109), prepareSmartAiSession(L1129), runSmartAiTouchStrokes(L1172), applySmartAiCutout(L1222), applyManualCutoutErase(L1264), onCleared(L1357), refreshGalleryCandidates(L1371), addPickedPhotoUris(L1385), applyDateRange(L1398), cycleImportWindow(L1409), toggleCandidateSelection(L1415), chooseSameDayOption(L1423), clearImportCandidates(L1430), setConflictReplace(L1442), toggleUndatedAssign(L1450), toggleOutOfWindowExpanded(L1459), startBatchImport(L1463), resolveBatchFailure(L1574), closeBatchResultAndGoToCalendar(L1580), setRunwayMode(L1589), openCalendarDate(L1593), toggleRunwayBeforeAfterMonochrome(L1613), openLookbookCoverModal(L1617), dismissLookbookCoverModal(L1621), selectRunwayEdition(L1625), selectRunwayBackdrop(L1637), toggleRunwayAutoRotateBackdrop(L1648), setRunwayBackdropBlur(L1658), setRunwayPeriod(L1662), setCustomBackdropUri(L1666), enrichMissingRunwayMetadata(L1676), saveRunwayStagePoster(L1740), exportAndShareMonthlyPoster(L1755), setCutoutMode(L2143), toggleStickerBorder(L2154), toggleRunwayShutterSound(L2158), preDownloadCutoutModel(L2162), checkForAppUpdate(L2198), downloadAndInstallUpdate(L2220)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (856 L) - CutoutBrushEditorModal(L99)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (329 L) - randomCutoutCaptions(L90), CutoutScanningOverlay(L113)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (1029 L) - EditorialBackdropRenderer(L188), EditorialRunwayStage(L255), triggerPoke(L500)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (218 L) - PaperDollStand(L53), triggerPoke(L144)
- `app/src/main/java/com/entryway/runway/ui/components/TiltParallaxSensor.kt` (97 L) - rememberTiltParallax(L26)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (2894 L) - CalendarScreen(L181)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (1955 L) - RunwayScreen(L141)

## Unit Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
