# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v1.1.0`, `versionCode = 19`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v1.1.0` / `versionCode 19`)
- `app/src/main/AndroidManifest.xml` — `largeHeap`, ML Kit metadata, FileProvider
- `scripts/update-map.ps1` — Automatic Kotlin symbol & line-number indexer
- `app/src/main/res/drawable-nodpi/` — Google Flow art assets (`ic_launcher_foreground.png`, `ic_cutout_scissors.png`, `ic_settings_gear.png`)
- `app/src/main/java/com/entryway/runway/MainActivity.kt` (20 L) - MainActivity(L10), onCreate(L11)

## Data, Domain & AI Media Engine
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` (163 L) - ReleaseInfo(L14), AppUpdater(L22), checkLatestRelease(L27), downloadApk(L87), launchApkInstaller(L134), extractSemver(L148), compareSemver(L153)
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` (220 L) - MainTab(L6), SeasonId(L13), WeatherType(L20), SeasonPreset(L27), seasonForYearMonth(L38), StageViewMode(L59), SaveType(L65), OutfitRecord(L70), ImportDatePreset(L78), ImportWindow(L86), ImportCandidate(L99), RunwayMode(L110), RunwayTransitionStyle(L116), RunwayPeriod(L122), MagazineEdition(L128), RunwayLookItem(L175), BackdropVisual(L180), RunwayBackdrop(L186)
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` (139 L) - OutfitRepository(L16), loadRecordsByMonth(L26), persistAll(L76), saveOriginalBitmap(L97), saveCutoutBitmap(L105), saveBitmapToGallery(L113)
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` (212 L) - SameDayGroup(L7), ExistingDateConflict(L14), UndatedItem(L22), ClassifiedImportResult(L27), ImportClassifier(L35), isInDateRange(L37), isInTimeWindow(L45), classify(L50), classifySelected(L141)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` (149 L) - GalleryScanResult(L19), GalleryScanner(L24), scanRecentPhotos(L28), candidateFromUri(L59), loadBitmapFromUri(L91)
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` (1326 L) - CutoutMode(L37), ManualEraseStroke(L42), SmartStrokeMode(L47), SmartTouchStroke(L52), DetectedSubjectItem(L57), Sam2CutoutSession(L81), segmentPoints(L94), close(L204), SubjectCutoutEngine(L214), modelFile(L248), isModelDownloaded(L251), ensureModelDownloaded(L256), ensureSam21Downloaded(L276), extractForegroundCutout(L393), applyManualEraseStrokes(L951), openSam2Session(L1060), applyEraseStrokesToMatte(L1162), buildCutoutFromMatte(L1207), detectMultipleSubjects(L1230), buildCutoutFromSelectedSubjects(L1284)

## UI, Components & Screens
- `app/src/main/java/com/entryway/runway/ui/theme/Theme.kt` (42 L) - AppColors(L8), EntrywayRunwayTheme(L37)
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (261 L) - MainApp(L48)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (2003 L) - BatchSavedItem(L66), BatchPhase(L72), CutoutEditTarget(L92), BatchFailureResolution(L101), UpdateUiState(L116), MainUiState(L126), runwayShowItems(L209), growthLineup(L226), confirmedImportItems(L242), MainViewModel(L263), selectTab(L306), openCameraForDate(L320), stepMonth(L337), selectYearMonth(L352), cycleWeather(L366), setStageMode(L374), selectDay(L378), requestDeleteDay(L382), dismissDeleteModal(L388), confirmDeletePendingDay(L392), deleteDayWithUndo(L398), moveOrSwapDay(L427), undoCalendarAction(L471), toggleGhost(L501), toggleGuides(L502), setGhostAlpha(L503), toggleTimer(L504), onPhotoCaptured(L506), dismissCapturePreview(L512), saveCapturedPhoto(L518), importSinglePhotoForDate(L672), confirmBgCutoutSaveOriginal(L760), dismissBgCutoutFailure(L791), minimizeBgCutoutModal(L802), refineExistingCutout(L806), openCutoutBrushEditor(L889), openBatchFailureSamEditor(L933), dismissCutoutBrushEditor(L970), prepareSmartAiSession(L990), runSmartAiTouchStrokes(L1033), applySmartAiCutout(L1083), applyManualCutoutErase(L1125), onCleared(L1218), refreshGalleryCandidates(L1230), addPickedPhotoUris(L1244), applyDateRange(L1257), cycleImportWindow(L1268), toggleCandidateSelection(L1274), chooseSameDayOption(L1282), clearImportCandidates(L1289), setConflictReplace(L1301), toggleUndatedAssign(L1309), toggleOutOfWindowExpanded(L1318), startBatchImport(L1322), resolveBatchFailure(L1428), closeBatchResultAndGoToCalendar(L1434), setRunwayMode(L1443), selectRunwayEdition(L1448), selectRunwayBackdrop(L1461), toggleRunwayAutoRotateBackdrop(L1472), setRunwayTransition(L1482), setRunwayBackdropBlur(L1486), setRunwayPeriod(L1490), jumpToRunwaySlide(L1495), setCustomBackdropUri(L1506), toggleRunwayPlay(L1516), stepRunwaySlide(L1521), saveRunwayStagePoster(L1531), setCutoutMode(L1880), toggleStickerBorder(L1884), toggleRunwayShutterSound(L1888), preDownloadCutoutModel(L1892), checkForAppUpdate(L1923), downloadAndInstallUpdate(L1945)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (856 L) - CutoutBrushEditorModal(L99)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (329 L) - randomCutoutCaptions(L90), CutoutScanningOverlay(L113)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (1017 L) - EditorialBackdropRenderer(L188), EditorialRunwayStage(L255), triggerPoke(L500)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (190 L) - PaperDollStand(L49), triggerPoke(L128)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (1750 L) - CalendarScreen(L104)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (1129 L) - RunwayScreen(L110)

## Unit Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
