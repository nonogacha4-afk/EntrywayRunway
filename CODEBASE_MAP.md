# CODEBASE_MAP.md — EntrywayRunway (현관 런웨이 Android)

> Auto-indexed Line Map (`v1.0.17`, `versionCode = 18`). Refresh after edits with:
> `powershell -ExecutionPolicy Bypass -File scripts/update-map.ps1`

## Build, Scripts & Resources
- `gradle/libs.versions.toml` — Version catalog (AGP, Kotlin, Compose BOM, CameraX, ONNX Runtime, ML Kit, MediaPipe, Coil)
- `app/build.gradle.kts` — App config & dependencies (`v1.0.17` / `versionCode 18`)
- `app/src/main/AndroidManifest.xml` — `largeHeap`, ML Kit metadata, FileProvider
- `scripts/update-map.ps1` — Automatic Kotlin symbol & line-number indexer
- `app/src/main/res/drawable-nodpi/` — Google Flow art assets (`ic_launcher_foreground.png`, `ic_cutout_scissors.png`, `ic_settings_gear.png`)
- `app/src/main/java/com/entryway/runway/MainActivity.kt` (20 L) - MainActivity(L10), onCreate(L11)

## Data, Domain & AI Media Engine
- `app/src/main/java/com/entryway/runway/data/AppUpdater.kt` (163 L) - ReleaseInfo(L14), AppUpdater(L22), checkLatestRelease(L27), downloadApk(L87), launchApkInstaller(L134), extractSemver(L148), compareSemver(L153)
- `app/src/main/java/com/entryway/runway/data/OutfitModels.kt` (135 L) - MainTab(L6), SeasonId(L13), WeatherType(L20), SeasonPreset(L27), seasonForYearMonth(L38), StageViewMode(L59), SaveType(L65), OutfitRecord(L70), ImportDatePreset(L78), ImportWindow(L86), ImportCandidate(L99), RunwayMode(L110), BackdropVisual(L115), RunwayBackdrop(L121)
- `app/src/main/java/com/entryway/runway/data/OutfitRepository.kt` (139 L) - OutfitRepository(L16), loadRecordsByMonth(L26), persistAll(L76), saveOriginalBitmap(L97), saveCutoutBitmap(L105), saveBitmapToGallery(L113)
- `app/src/main/java/com/entryway/runway/domain/ImportClassifier.kt` (212 L) - SameDayGroup(L7), ExistingDateConflict(L14), UndatedItem(L22), ClassifiedImportResult(L27), ImportClassifier(L35), isInDateRange(L37), isInTimeWindow(L45), classify(L50), classifySelected(L141)
- `app/src/main/java/com/entryway/runway/media/GalleryScanner.kt` (149 L) - GalleryScanResult(L19), GalleryScanner(L24), scanRecentPhotos(L28), candidateFromUri(L59), loadBitmapFromUri(L91)
- `app/src/main/java/com/entryway/runway/media/SubjectCutoutEngine.kt` (1326 L) - CutoutMode(L37), ManualEraseStroke(L42), SmartStrokeMode(L47), SmartTouchStroke(L52), DetectedSubjectItem(L57), Sam2CutoutSession(L81), segmentPoints(L94), close(L204), SubjectCutoutEngine(L214), modelFile(L248), isModelDownloaded(L251), ensureModelDownloaded(L256), ensureSam21Downloaded(L276), extractForegroundCutout(L393), applyManualEraseStrokes(L951), openSam2Session(L1060), applyEraseStrokesToMatte(L1162), buildCutoutFromMatte(L1207), detectMultipleSubjects(L1230), buildCutoutFromSelectedSubjects(L1284)

## UI, Components & Screens
- `app/src/main/java/com/entryway/runway/ui/theme/Theme.kt` (42 L) - AppColors(L8), EntrywayRunwayTheme(L37)
- `app/src/main/java/com/entryway/runway/ui/MainApp.kt` (255 L) - MainApp(L48)
- `app/src/main/java/com/entryway/runway/ui/MainViewModel.kt` (1636 L) - BatchSavedItem(L57), BatchPhase(L63), CutoutEditTarget(L83), BatchFailureResolution(L92), UpdateUiState(L107), MainUiState(L117), growthLineup(L195), confirmedImportItems(L211), MainViewModel(L232), selectTab(L275), openCameraForDate(L289), stepMonth(L306), selectYearMonth(L321), cycleWeather(L335), setStageMode(L343), selectDay(L347), requestDeleteDay(L351), dismissDeleteModal(L357), confirmDeletePendingDay(L361), deleteDayWithUndo(L367), moveOrSwapDay(L396), undoCalendarAction(L440), toggleGhost(L470), toggleGuides(L471), setGhostAlpha(L472), toggleTimer(L473), onPhotoCaptured(L475), dismissCapturePreview(L481), saveCapturedPhoto(L487), importSinglePhotoForDate(L641), confirmBgCutoutSaveOriginal(L729), dismissBgCutoutFailure(L760), minimizeBgCutoutModal(L771), refineExistingCutout(L775), openCutoutBrushEditor(L858), openBatchFailureSamEditor(L902), dismissCutoutBrushEditor(L939), prepareSmartAiSession(L959), runSmartAiTouchStrokes(L1002), applySmartAiCutout(L1052), applyManualCutoutErase(L1094), onCleared(L1187), refreshGalleryCandidates(L1199), addPickedPhotoUris(L1213), applyDateRange(L1226), cycleImportWindow(L1237), toggleCandidateSelection(L1243), chooseSameDayOption(L1251), clearImportCandidates(L1258), setConflictReplace(L1270), toggleUndatedAssign(L1278), toggleOutOfWindowExpanded(L1287), startBatchImport(L1291), resolveBatchFailure(L1397), closeBatchResultAndGoToCalendar(L1403), setRunwayMode(L1412), selectRunwayBackdrop(L1417), setCustomBackdropUri(L1421), toggleRunwayPlay(L1430), stepRunwaySlide(L1435), saveRunwayStagePoster(L1445), setCutoutMode(L1514), toggleStickerBorder(L1518), toggleRunwayShutterSound(L1522), preDownloadCutoutModel(L1526), checkForAppUpdate(L1557), downloadAndInstallUpdate(L1579)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutBrushEditorModal.kt` (856 L) - CutoutBrushEditorModal(L99)
- `app/src/main/java/com/entryway/runway/ui/components/CutoutScanningOverlay.kt` (329 L) - randomCutoutCaptions(L90), CutoutScanningOverlay(L113)
- `app/src/main/java/com/entryway/runway/ui/components/EditorialRunwayCatwalk.kt` (621 L) - EditorialRunwayStage(L171), triggerPoke(L365)
- `app/src/main/java/com/entryway/runway/ui/components/OutfitImageHelper.kt` (71 L) - rememberDrawableId(L18), resolveDrawableId(L26), OutfitRecordVisual(L31), CandidateVisual(L55)
- `app/src/main/java/com/entryway/runway/ui/components/PaperDollStand.kt` (190 L) - PaperDollStand(L49), triggerPoke(L128)
- `app/src/main/java/com/entryway/runway/ui/screens/CalendarScreen.kt` (1750 L) - CalendarScreen(L104)
- `app/src/main/java/com/entryway/runway/ui/screens/CameraScreen.kt` (602 L) - CameraScreen(L87), triggerCapture(L117)
- `app/src/main/java/com/entryway/runway/ui/screens/ImportScreen.kt` (886 L) - ImportScreen(L71)
- `app/src/main/java/com/entryway/runway/ui/screens/RunwayScreen.kt` (508 L) - RunwayScreen(L54)

## Unit Tests
- `app/src/test/java/com/entryway/runway/ImportClassifierTest.kt` (103 L) - ImportClassifierTest(L11), timeWindow_usesHalfOpenInterval_excludes0759And1100(L24), classify_filtersByDateRangeAndSeparatesConflictsAndUndated(L34), classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts(L75)
