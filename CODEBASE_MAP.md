# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v4.8.0`, `versionCode = 48`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v4.8.0` / `versionCode 48`)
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
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (284 L) - MainApp(L48)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (2311 L) - BatchSavedItem(L74), BatchPhase(L80), CutoutEditTarget(L100), BatchFailureResolution(L109), UpdateUiState(L124), CalendarBgMode(L134), MainUiState(L139), allChronologicalLooks(L231), runwayShowItems(L238), growthLineup(L250), confirmedImportItems(L266), MainViewModel(L287), selectTab(L351), openCameraForDate(L366), stepMonth(L383), selectYearMonth(L404), cycleWeather(L424), setStageMode(L432), selectDay(L436), toggleStageCutoutStyle(L450), refreshCalendarSelectedDayWeather(L491), requestDeleteDay(L535), dismissDeleteModal(L541), confirmDeletePendingDay(L545), deleteDayWithUndo(L551), moveOrSwapDay(L580), undoCalendarAction(L624), toggleGhost(L654), toggleGuides(L655), setGhostAlpha(L656), toggleTimer(L657), onPhotoCaptured(L659), dismissCapturePreview(L665), saveCapturedPhoto(L671), importSinglePhotoForDate(L827), confirmBgCutoutSaveOriginal(L916), dismissBgCutoutFailure(L947), minimizeBgCutoutModal(L958), refineExistingCutout(L962), openCutoutBrushEditor(L1045), openBatchFailureSamEditor(L1089), dismissCutoutBrushEditor(L1126), prepareSmartAiSession(L1146), runSmartAiTouchStrokes(L1189), applySmartAiCutout(L1239), applyManualCutoutErase(L1281), onCleared(L1374), refreshGalleryCandidates(L1388), addPickedPhotoUris(L1402), applyDateRange(L1415), cycleImportWindow(L1426), toggleCandidateSelection(L1432), chooseSameDayOption(L1440), clearImportCandidates(L1447), setConflictReplace(L1459), toggleUndatedAssign(L1467), toggleOutOfWindowExpanded(L1476), startBatchImport(L1480), resolveBatchFailure(L1591), closeBatchResultAndGoToCalendar(L1597), setRunwayMode(L1606), openCalendarDate(L1610), toggleRunwayBeforeAfterMonochrome(L1630), openLookbookCoverModal(L1634), dismissLookbookCoverModal(L1638), selectRunwayEdition(L1642), selectRunwayBackdrop(L1654), toggleRunwayAutoRotateBackdrop(L1665), setRunwayBackdropBlur(L1675), setRunwayPeriod(L1679), setCustomBackdropUri(L1683), enrichMissingRunwayMetadata(L1693), saveRunwayStagePoster(L1757), exportAndShareMonthlyPoster(L1772), setCalendarBgMode(L2160), selectCalendarTheme(L2171), setCutoutMode(L2189), toggleStickerBorder(L2200), toggleRunwayShutterSound(L2204), preDownloadCutoutModel(L2208), checkForAppUpdate(L2244), downloadAndInstallUpdate(L2266)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (856 L) - CutoutBrushEditorModal(L99)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (329 L) - randomCutoutCaptions(L90), CutoutScanningOverlay(L113)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (1029 L) - EditorialBackdropRenderer(L188), EditorialRunwayStage(L255), triggerPoke(L500)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (218 L) - PaperDollStand(L53), triggerPoke(L144)
- `app/src/main/java/com/entryway/runway/ui/components/TiltParallaxSensor.kt` (97 L) - rememberTiltParallax(L26)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (3379 L) - CalendarScreen(L196)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (1955 L) - RunwayScreen(L141)

## Unit Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
