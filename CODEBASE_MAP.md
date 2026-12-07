# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v1.2.0`, `versionCode = 20`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v1.2.0` / `versionCode 20`)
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
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (263 L) - MainApp(L48)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (2081 L) - BatchSavedItem(L67), BatchPhase(L73), CutoutEditTarget(L93), BatchFailureResolution(L102), UpdateUiState(L117), MainUiState(L127), allChronologicalLooks(L212), runwayShowItems(L219), growthLineup(L231), confirmedImportItems(L247), MainViewModel(L268), selectTab(L313), openCameraForDate(L326), stepMonth(L343), selectYearMonth(L358), cycleWeather(L372), setStageMode(L380), selectDay(L384), requestDeleteDay(L388), dismissDeleteModal(L394), confirmDeletePendingDay(L398), deleteDayWithUndo(L404), moveOrSwapDay(L433), undoCalendarAction(L477), toggleGhost(L507), toggleGuides(L508), setGhostAlpha(L509), toggleTimer(L510), onPhotoCaptured(L512), dismissCapturePreview(L518), saveCapturedPhoto(L524), importSinglePhotoForDate(L680), confirmBgCutoutSaveOriginal(L769), dismissBgCutoutFailure(L800), minimizeBgCutoutModal(L811), refineExistingCutout(L815), openCutoutBrushEditor(L898), openBatchFailureSamEditor(L942), dismissCutoutBrushEditor(L979), prepareSmartAiSession(L999), runSmartAiTouchStrokes(L1042), applySmartAiCutout(L1092), applyManualCutoutErase(L1134), onCleared(L1227), refreshGalleryCandidates(L1239), addPickedPhotoUris(L1253), applyDateRange(L1266), cycleImportWindow(L1277), toggleCandidateSelection(L1283), chooseSameDayOption(L1291), clearImportCandidates(L1298), setConflictReplace(L1310), toggleUndatedAssign(L1318), toggleOutOfWindowExpanded(L1327), startBatchImport(L1331), resolveBatchFailure(L1442), closeBatchResultAndGoToCalendar(L1448), setRunwayMode(L1457), openCalendarDate(L1461), toggleRunwayBeforeAfterMonochrome(L1475), openLookbookCoverModal(L1479), dismissLookbookCoverModal(L1483), selectRunwayEdition(L1487), selectRunwayBackdrop(L1499), toggleRunwayAutoRotateBackdrop(L1510), setRunwayBackdropBlur(L1520), setRunwayPeriod(L1524), setCustomBackdropUri(L1528), enrichMissingRunwayMetadata(L1538), saveRunwayStagePoster(L1602), setCutoutMode(L1971), toggleStickerBorder(L1975), toggleRunwayShutterSound(L1979), preDownloadCutoutModel(L1983), checkForAppUpdate(L2014), downloadAndInstallUpdate(L2036)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (856 L) - CutoutBrushEditorModal(L99)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (329 L) - randomCutoutCaptions(L90), CutoutScanningOverlay(L113)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (1029 L) - EditorialBackdropRenderer(L188), EditorialRunwayStage(L255), triggerPoke(L500)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (190 L) - PaperDollStand(L49), triggerPoke(L128)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (1750 L) - CalendarScreen(L104)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (1766 L) - RunwayScreen(L141)

## Unit Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
