# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v1.4.1`, `versionCode = 25`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v1.4.1` / `versionCode 25`)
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
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` (1326 L) - CutoutMode(L37), ManualEraseStroke(L42), SmartStrokeMode(L47), SmartTouchStroke(L52), DetectedSubjectItem(L57), Sam2CutoutSession(L81), segmentPoints(L94), close(L204), SubjectCutoutEngine(L214), modelFile(L248), isModelDownloaded(L251), ensureModelDownloaded(L256), ensureSam21Downloaded(L276), extractForegroundCutout(L393), applyManualEraseStrokes(L951), openSam2Session(L1060), applyEraseStrokesToMatte(L1162), buildCutoutFromMatte(L1207), detectMultipleSubjects(L1230), buildCutoutFromSelectedSubjects(L1284)

## UI, Components & Screens
- `app/src/main/java/com/entryway/runway/ui/theme/Theme.kt` (42 L) - AppColors(L8), EntrywayRunwayTheme(L37)
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (281 L) - MainApp(L48)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (2155 L) - BatchSavedItem(L71), BatchPhase(L77), CutoutEditTarget(L97), BatchFailureResolution(L106), UpdateUiState(L121), MainUiState(L131), allChronologicalLooks(L219), runwayShowItems(L226), growthLineup(L238), confirmedImportItems(L254), MainViewModel(L275), selectTab(L327), openCameraForDate(L342), stepMonth(L359), selectYearMonth(L375), cycleWeather(L390), setStageMode(L398), selectDay(L402), refreshCalendarSelectedDayWeather(L412), requestDeleteDay(L456), dismissDeleteModal(L462), confirmDeletePendingDay(L466), deleteDayWithUndo(L472), moveOrSwapDay(L501), undoCalendarAction(L545), toggleGhost(L575), toggleGuides(L576), setGhostAlpha(L577), toggleTimer(L578), onPhotoCaptured(L580), dismissCapturePreview(L586), saveCapturedPhoto(L592), importSinglePhotoForDate(L748), confirmBgCutoutSaveOriginal(L837), dismissBgCutoutFailure(L868), minimizeBgCutoutModal(L879), refineExistingCutout(L883), openCutoutBrushEditor(L966), openBatchFailureSamEditor(L1010), dismissCutoutBrushEditor(L1047), prepareSmartAiSession(L1067), runSmartAiTouchStrokes(L1110), applySmartAiCutout(L1160), applyManualCutoutErase(L1202), onCleared(L1295), refreshGalleryCandidates(L1307), addPickedPhotoUris(L1321), applyDateRange(L1334), cycleImportWindow(L1345), toggleCandidateSelection(L1351), chooseSameDayOption(L1359), clearImportCandidates(L1366), setConflictReplace(L1378), toggleUndatedAssign(L1386), toggleOutOfWindowExpanded(L1395), startBatchImport(L1399), resolveBatchFailure(L1510), closeBatchResultAndGoToCalendar(L1516), setRunwayMode(L1525), openCalendarDate(L1529), toggleRunwayBeforeAfterMonochrome(L1545), openLookbookCoverModal(L1549), dismissLookbookCoverModal(L1553), selectRunwayEdition(L1557), selectRunwayBackdrop(L1569), toggleRunwayAutoRotateBackdrop(L1580), setRunwayBackdropBlur(L1590), setRunwayPeriod(L1594), setCustomBackdropUri(L1598), enrichMissingRunwayMetadata(L1608), saveRunwayStagePoster(L1672), shuffleCalendarTheme(L2041), setCutoutMode(L2045), toggleStickerBorder(L2049), toggleRunwayShutterSound(L2053), preDownloadCutoutModel(L2057), checkForAppUpdate(L2088), downloadAndInstallUpdate(L2110)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (856 L) - CutoutBrushEditorModal(L99)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (329 L) - randomCutoutCaptions(L90), CutoutScanningOverlay(L113)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (1029 L) - EditorialBackdropRenderer(L188), EditorialRunwayStage(L255), triggerPoke(L500)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (203 L) - PaperDollStand(L50), triggerPoke(L140)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (2115 L) - CalendarScreen(L166)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (1955 L) - RunwayScreen(L141)

## Unit Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
