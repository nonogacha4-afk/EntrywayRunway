# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v4.13.1`, `versionCode = 58`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v4.13.1` / `versionCode 58`)
- `app/src/main/AndroidManifest.xml` — `largeHeap`, ML Kit metadata, FileProvider
- `scripts/update-map.ps1` — Automatic Kotlin symbol & line-number indexer
- `scripts/prune-releases.ps1` — Prunes older GitHub releases & orphan tags (max 5 retained)
- `GLOSSARY.md` & `docs/adr/` — Shared domain vocabulary & architecture decision records (ADR-0001..0005)
- `app/src/main/res/drawable-nodpi/` — Google Flow art assets (`ic_launcher_foreground.png`, `ic_cutout_scissors.png`, `ic_settings_gear.png`)
- `app/src/main/java/com/entryway/runway/MainActivity.kt` (20 L) - MainActivity(L10), onCreate(L11)

## Data, Domain & AI Media Engine
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` (187 L) - ReleaseInfo(L19), AppUpdater(L27), checkLatestRelease(L32), downloadApk(L92), launchApkInstaller(L158), extractSemver(L172), compareSemver(L177)
- `app/src/main/java/com/entryway/runway/data/CalendarThemeModels.kt` (586 L) - MotionCadence(L3), StageCompositionMeta(L14), CalendarThemePalette(L32), MultiplaneDioramaSpec(L50), CalendarThemeSpec(L61), findCalendarTheme(L585)
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` (223 L) - MainTab(L6), SeasonId(L13), WeatherType(L20), SeasonPreset(L27), seasonForYearMonth(L38), StageViewMode(L59), SaveType(L65), OutfitRecord(L70), ImportDatePreset(L82), ImportWindow(L90), ImportCandidate(L103), RunwayMode(L114), RunwayTransitionStyle(L119), RunwayPeriod(L125), MagazineEdition(L131), RunwayLookItem(L178), BackdropVisual(L183), RunwayBackdrop(L189)
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` (147 L) - OutfitRepository(L16), loadRecordsByMonth(L26), persistAll(L80), saveOriginalBitmap(L105), saveCutoutBitmap(L113), saveBitmapToGallery(L121)
- `app/src/main/java/com/entryway/runway/domain/BrushEditorHistory.kt` (39 L) - BrushEditorHistory(L9), push(L16), undo(L19), redo(L23), clear(L27)
- `app/src/main/java/com/entryway/runway/domain/DioramaMath.kt` (49 L) - DioramaMath(L7), lerpFloat(L14), computePanoramaSize(L17), computeMaxLayerShiftPx(L23), computePanBasePx(L26), computeL4DropPx(L35), stepExponentialSmoothing(L38)
- `app/src/main/java/com/entryway/runway/domain/DownloadProgressTracker.kt` (66 L) - DownloadProgressSnapshot(L9), DownloadProgressTracker(L25), computeRate(L31), formatBytesMb(L36), formatSpeed(L41), formatProgressLabel(L50), validateDownloadedApk(L61)
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` (212 L) - SameDayGroup(L7), ExistingDateConflict(L14), UndatedItem(L22), ClassifiedImportResult(L27), ImportClassifier(L35), isInDateRange(L37), isInTimeWindow(L45), classify(L50), classifySelected(L141)
- `app/src/main/java/com/entryway/runway/media/CutoutModels.kt` (189 L) - CutoutMode(L18), ManualEraseStroke(L24), SmartStrokeMode(L29), SmartTouchStroke(L34), DetectedSubjectItem(L39), EncodedSam2Embeddings(L49), Sam2CutoutSession(L63), segmentPoints(L76), close(L186)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` (149 L) - GalleryScanResult(L19), GalleryScanner(L24), scanRecentPhotos(L28), candidateFromUri(L59), loadBitmapFromUri(L91)
- `app/src/main/java/com/entryway/runway/media/LocationWeatherService.kt` (139 L) - LocationWeatherInfo(L21), LocationWeatherService(L28), resolveForDate(L32)
- `app/src/main/java/com/entryway/runway/media/MattePostProcessor.kt` (305 L) - MattePostProcessor(L14), buildCutoutBitmap(L19), computeEuclideanDistanceSq(L171), edt1d(L208), smoothstep(L244), scaleDownIfNeeded(L250), floatToHalf(L262), halfToFloat(L284)
- `app/src/main/java/com/entryway/runway/media/MonthlyPosterExporter.kt` (404 L) - MonthlyPosterExporter(L30), renderMonthlyPosterBitmap(L32)
- `app/src/main/java/com/entryway/runway/media/RunwayPosterRenderer.kt` (386 L) - RunwayPosterRenderer(L31), render(L107)
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` (1043 L) - SubjectCutoutEngine(L42), modelFile(L80), biRefNetModelFile(L83), isModelDownloaded(L86), isBiRefNetDownloaded(L91), isModelDownloadedForMode(L96), ensureModelDownloaded(L102), ensureBiRefNetDownloaded(L117), ensureSam21Downloaded(L132), extractForegroundCutout(L249), applyManualEraseStrokes(L668), openSam2Session(L777), applyEraseStrokesToMatte(L879), buildCutoutFromMatte(L924), detectMultipleSubjects(L947), buildCutoutFromSelectedSubjects(L1001)
- `app/src/main/java/com/entryway/runway/media/ThemeCutoutStylizer.kt` (386 L) - ThemeCutoutStylizer(L21), stylize(L53), close(L383)

## UI, Components & Screens
- `app/src/main/java/com/entryway/runway/ui/theme/Theme.kt` (42 L) - AppColors(L8), EntrywayRunwayTheme(L37)
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (246 L) - MainApp(L49)
- `app/src/main/java/com/entryway/runway/ui/MainUiState.kt` (245 L) - BatchSavedItem(L31), BatchPhase(L37), CutoutEditTarget(L57), BatchFailureResolution(L66), clampYearMonth(L75), UpdateUiState(L81), CalendarBgMode(L93), MainUiState(L98), allChronologicalLooks(L191), runwayShowItems(L198), growthLineup(L210), confirmedImportItems(L226)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (1800 L) - MainViewModel(L58), selectTab(L124), openCameraForDate(L139), stepMonth(L156), selectYearMonth(L178), cycleWeather(L199), setStageMode(L224), selectDay(L228), toggleStageCutoutStyle(L243), refreshCalendarSelectedDayWeather(L284), requestDeleteDay(L328), dismissDeleteModal(L334), confirmDeletePendingDay(L338), deleteDayWithUndo(L344), moveOrSwapDay(L373), undoCalendarAction(L417), toggleGhost(L447), toggleGuides(L448), setGhostAlpha(L449), toggleTimer(L450), onPhotoCaptured(L452), dismissCapturePreview(L458), saveCapturedPhoto(L464), importSinglePhotoForDate(L620), confirmBgCutoutSaveOriginal(L709), dismissBgCutoutFailure(L740), minimizeBgCutoutModal(L751), refineExistingCutout(L755), openCutoutBrushEditor(L838), openBatchFailureSamEditor(L882), dismissCutoutBrushEditor(L919), prepareSmartAiSession(L939), runSmartAiTouchStrokes(L982), applySmartAiCutout(L1032), applyManualCutoutErase(L1074), onCleared(L1167), refreshGalleryCandidates(L1181), addPickedPhotoUris(L1195), applyDateRange(L1208), cycleImportWindow(L1219), toggleCandidateSelection(L1225), chooseSameDayOption(L1233), clearImportCandidates(L1240), setConflictReplace(L1252), toggleUndatedAssign(L1260), toggleOutOfWindowExpanded(L1269), startBatchImport(L1273), resolveBatchFailure(L1384), closeBatchResultAndGoToCalendar(L1390), setRunwayMode(L1399), openCalendarDate(L1403), toggleRunwayBeforeAfterMonochrome(L1423), openLookbookCoverModal(L1427), dismissLookbookCoverModal(L1431), selectRunwayEdition(L1435), selectRunwayBackdrop(L1447), toggleRunwayAutoRotateBackdrop(L1458), setRunwayBackdropBlur(L1468), setRunwayPeriod(L1472), setCustomBackdropUri(L1476), enrichMissingRunwayMetadata(L1486), saveRunwayStagePoster(L1550), exportAndShareMonthlyPoster(L1565), exportStageSnapshot(L1599), setCalendarBgMode(L1626), selectCalendarTheme(L1637), setCutoutMode(L1655), toggleStickerBorder(L1666), toggleRunwayShutterSound(L1670), preDownloadCutoutModel(L1674), checkForAppUpdate(L1710), downloadAndInstallUpdate(L1733), cancelAppUpdateDownload(L1776)
- `app/src/main/java/com/entryway/runway/ui/ScreenActions.kt` (123 L) - CalendarActions(L19), RunwayActions(L57)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (925 L) - CutoutBrushEditorModal(L103)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (353 L) - randomCutoutCaptions(L95), CutoutScanningOverlay(L118)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (1029 L) - EditorialBackdropRenderer(L188), EditorialRunwayStage(L255), triggerPoke(L500)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (271 L) - PaperDollStand(L54), triggerPoke(L146)
- `app/src/main/java/com/entryway/runway/ui/components/TiltParallaxSensor.kt` (127 L) - rememberTiltParallax(L38)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarDayCell.kt` (302 L) - DayCellParams(L58), CalendarDayCell(L76)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarDioramaStage.kt` (986 L) - ArtwallStageParams(L99), SeasonalArtwallStage(L120)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarModals.kt` (358 L) - CalendarDeleteConfirmDialog(L43), CalendarDayActionOverlay(L87), CalendarBgCutoutFailedDialog(L218), CalendarMonthPickerOverlay(L262)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarSettingsSheet.kt` (572 L) - CalendarSettingsSheet(L53)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarThemeUi.kt` (50 L) - CalendarUiColors(L10)
- `app/src/main/java/com/entryway/runway/ui/screens/calendar/CalendarWeatherFx.kt` (596 L) - StageModeThemeIcon(L49), StageWeatherThemeIcon(L175), IllustratedWeatherOverlay(L324), WeatherParticleCanvas(L462)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (1282 L) - CalendarScreen(L115)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/runway/RunwayBeforeAfterStage.kt` (484 L) - CurtainPickTarget(L77), CompactCurtainCard(L84), BeforeAfterCurtainStage(L165)
- `app/src/main/java/com/entryway/runway/ui/screens/runway/RunwayGrowthStages.kt` (450 L) - GrowthCompareMode(L66), GrowthHeightRulerStage(L73), GrowthFilmTimelapseStage(L267), decodeLookBitmap(L417), measureCutoutHeadTopFrac(L429)
- `app/src/main/java/com/entryway/runway/ui/screens/runway/RunwayLookbookAndSheets.kt` (530 L) - RunwaySheet(L58), LookbookContactSheetStage(L65), EditionAndBackdropSheet(L240), DirectionSettingsSheet(L417)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (637 L) - RunwayScreen(L73)

## Unit Tests
- `app/src/test/java/com/entryway/runway/AppUpdaterTest.kt` (45 L) - AppUpdaterTest(L8), extractSemver_parsesTaggedAndPreReleaseVersions(L11), compareSemver_comparesMajorMinorPatchAccurately(L19), compareSemver_handlesPartialStringsWithoutThrowing(L28), extractThenCompare_ordersGithubReleaseTags(L35), extractSemver_prefersFirstNumericTriplet(L42)
- `app/src/test/java/com/entryway/runway/BrushEditorHistoryTest.kt` (71 L) - BrushEditorHistoryTest(L10), push_appendsStrokeAndClearsRedoStack(L18), undoAndRedo_preserveLifoOrderAndHandleEmptySafely(L33), clear_resetsBothUndoAndRedoStacks(L55), clampBrushFraction_and_brushRadiusPx_enforceBoundsAndScale(L63)
- `app/src/test/java/com/entryway/runway/DioramaMathTest.kt` (87 L) - DioramaMathTest(L9), lerpFloat_returnsEndpointsAndMidpoint(L12), computePanoramaSize_handlesSquareAndWideAspects(L19), computeMaxLayerShiftPx_neverNegativeAndWideIsOver2xSquare(L36), computePanBasePx_clampsInputAndPreservesZeroEdgeGapInvariant(L46), computeL4DropPx_clampsFractionToZeroAndPointOneEight(L59), stepExponentialSmoothing_handlesZeroOrNegativeDtAndNeverOvershoots(L66), stepExponentialSmoothing_isFrameRateInvariant(L81)
- `app/src/test/java/com/entryway/runway/DownloadProgressTrackerTest.kt` (57 L) - DownloadProgressTrackerTest(L10), computeRate_handlesZeroOrNegativeElapsedSafely(L13), formatSpeed_distinguishesKbAndMbPerSec(L20), formatProgressLabel_includesPercentSizeAndSpeedWhenKnown(L27), formatProgressLabel_fallsBackCleanlyWhenTotalUnknown(L40), validateDownloadedApk_rejectsEmptyOrTruncatedFiles(L50)
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
- `app/src/test/java/com/entryway/runway/MainUiStateTest.kt` (126 L) - MainUiStateTest(L17), clampYearMonth_respectsMinMaxBounds(L37), allChronologicalLooks_sortsMonthsAndDaysAscending(L44), runwayShowItems_filtersWeekMonthAllCorrectly(L57), growthLineup_prefersMultiYearMatchOtherwiseLatest5InMonth(L73), confirmedImportItems_respectsSelectionsConflictsAndAssignedUndated(L92)
- `app/src/test/java/com/entryway/runway/MatteMathTest.kt` (50 L) - MatteMathTest(L7), smoothstep_clampsAndInterpolatesMidpoint(L10), floatToHalf_and_halfToFloat_roundTripKeyValues(L17), computeEuclideanDistanceSq_singleCenterSeedProducesExactSqDistances(L27), computeEuclideanDistanceSq_fullyOpaqueMaskHasAllZeroDistances(L43)
- `app/src/test/java/com/entryway/runway/ThemeAndSeasonTest.kt` (60 L) - ThemeAndSeasonTest(L15), calendarThemeCatalog_hasUniqueNonBlankIds(L18), findCalendarTheme_resolvesKnownIdsAndFallsBackOnUnknown(L26), doodleBeach_has5LayerWidePanoramaSpec(L33), doodleField_hasSquare4BackgroundLayerSpec(L42), seasonForYearMonth_mapsAll12MonthsCorrectly(L51)
