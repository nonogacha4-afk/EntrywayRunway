package com.entryway.runway.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.entryway.runway.data.MainTab
import com.entryway.runway.ui.components.CutoutBrushEditorModal
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.screens.CalendarScreen
import com.entryway.runway.ui.screens.CameraScreen
import com.entryway.runway.ui.screens.ImportScreen
import com.entryway.runway.ui.screens.RunwayScreen
import com.entryway.runway.ui.theme.AppColors
import java.time.YearMonth

@Composable
fun MainApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isCamera = state.activeTab == MainTab.CAMERA

    BackHandler(enabled = state.editingCutoutTarget != null || state.activeTab != MainTab.CALENDAR) {
        if (state.editingCutoutTarget != null) {
            if (!state.isApplyingManualErase) {
                viewModel.dismissCutoutBrushEditor()
            }
            return@BackHandler
        }
        when (state.activeTab) {
            MainTab.CAMERA -> {
                if (state.pendingCapture != null) {
                    viewModel.dismissCapturePreview()
                } else {
                    viewModel.selectTab(MainTab.CALENDAR)
                }
            }
            MainTab.IMPORT -> {
                if (state.batchPhase is BatchPhase.Result) {
                    viewModel.closeBatchResultAndGoToCalendar()
                } else {
                    viewModel.selectTab(MainTab.CALENDAR)
                }
            }
            MainTab.RUNWAY -> viewModel.selectTab(MainTab.CALENDAR)
            MainTab.CALENDAR -> Unit
        }
    }

    val calTheme = state.currentCalendarTheme.palette
    val isCalendarTab = state.activeTab == MainTab.CALENDAR
    Scaffold(
        containerColor = when {
            isCamera -> AppColors.CameraBg
            isCalendarTab -> Color(calTheme.bgTop)
            else -> AppColors.BgPaper
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!isCamera) {
                WatercolorBottomBar(
                    activeTab = state.activeTab,
                    onSelectTab = viewModel::selectTab,
                    barBg = if (isCalendarTab) Color(calTheme.cardBase) else AppColors.CardBg,
                    borderColor = if (isCalendarTab) Color(calTheme.borderSubtle) else AppColors.BorderHairline,
                    activeAccent = if (isCalendarTab) Color(calTheme.accentPrimary) else AppColors.Terracotta,
                    activeSoftBg = if (isCalendarTab) Color(calTheme.accentSoft).copy(alpha = 0.20f) else AppColors.AccentSoft,
                    inactiveInk = if (isCalendarTab) Color(calTheme.inkSecondary) else AppColors.InkSecondary
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            when (state.activeTab) {
                MainTab.CALENDAR -> CalendarScreen(
                    state = state,
                    onStepSeason = viewModel::stepMonth,
                    onSelectYearMonth = viewModel::selectYearMonth,
                    onCycleWeather = viewModel::cycleWeather,
                    onSetStageMode = viewModel::setStageMode,
                    onSelectDay = viewModel::selectDay,
                    onRequestDeleteDay = viewModel::requestDeleteDay,
                    onConfirmDelete = viewModel::confirmDeletePendingDay,
                    onDismissDelete = viewModel::dismissDeleteModal,
                    onMoveOrSwapDay = viewModel::moveOrSwapDay,
                    onDeleteViaDropZone = viewModel::deleteDayWithUndo,
                    onUndo = viewModel::undoCalendarAction,
                    onCheckUpdate = { viewModel.checkForAppUpdate(silent = false) },
                    onInstallUpdate = viewModel::downloadAndInstallUpdate,
                    onToggleStickerBorder = viewModel::toggleStickerBorder,
                    onToggleRunwayShutterSound = viewModel::toggleRunwayShutterSound,
                    onSetCutoutMode = viewModel::setCutoutMode,
                    onPreDownloadCutoutModel = viewModel::preDownloadCutoutModel,
                    onImportPhotoForDate = viewModel::importSinglePhotoForDate,
                    onOpenCameraForDate = viewModel::openCameraForDate,
                    onConfirmBgCutoutOriginal = viewModel::confirmBgCutoutSaveOriginal,
                    onDismissBgCutoutFailure = viewModel::dismissBgCutoutFailure,
                    onRefineDayCutout = viewModel::refineExistingCutout,
                    onOpenBrushEditor = { ym, day -> viewModel.openCutoutBrushEditor(ym, day, fromImportBatch = false) },
                    onMinimizeBgCutout = viewModel::minimizeBgCutoutModal,
                    onRefreshCalendarWeather = viewModel::refreshCalendarSelectedDayWeather,
                    onToggleStageCutoutStyle = viewModel::toggleStageCutoutStyle,
                    onShareMonthlyPoster = viewModel::exportAndShareMonthlyPoster,
                    onExportStageSnapshot = viewModel::exportStageSnapshot,
                    onSetCalendarBgMode = viewModel::setCalendarBgMode,
                    onSelectCalendarTheme = viewModel::selectCalendarTheme
                )
                MainTab.CAMERA -> CameraScreen(
                    state = state,
                    onBackToCalendar = { viewModel.selectTab(MainTab.CALENDAR) },
                    onOpenImport = { viewModel.selectTab(MainTab.IMPORT) },
                    onToggleGhost = viewModel::toggleGhost,
                    onToggleGuides = viewModel::toggleGuides,
                    onSetGhostAlpha = viewModel::setGhostAlpha,
                    onToggleTimer = viewModel::toggleTimer,
                    onPhotoCaptured = viewModel::onPhotoCaptured,
                    onDismissConfirm = viewModel::dismissCapturePreview,
                    onSaveShot = viewModel::saveCapturedPhoto
                )
                MainTab.IMPORT -> ImportScreen(
                    state = state,
                    onAddPickedUris = viewModel::addPickedPhotoUris,
                    onClearCandidates = viewModel::clearImportCandidates,
                    onToggleReadyItem = viewModel::toggleCandidateSelection,
                    onChooseSameDay = viewModel::chooseSameDayOption,
                    onSetConflictReplace = viewModel::setConflictReplace,
                    onToggleUndatedAssign = viewModel::toggleUndatedAssign,
                    onStartBatch = viewModel::startBatchImport,
                    onResolveBatchFailure = viewModel::resolveBatchFailure,
                    onOpenBatchFailureSmartCutout = viewModel::openBatchFailureSamEditor,
                    onOpenBatchItemBrushEditor = { date ->
                        viewModel.openCutoutBrushEditor(YearMonth.from(date), date.dayOfMonth, fromImportBatch = true)
                    },
                    onCloseBatchResult = viewModel::closeBatchResultAndGoToCalendar
                )
                MainTab.RUNWAY -> RunwayScreen(
                    state = state,
                    onSetRunwayMode = viewModel::setRunwayMode,
                    onSelectEdition = viewModel::selectRunwayEdition,
                    onSelectBackdrop = viewModel::selectRunwayBackdrop,
                    onToggleAutoRotateBackdrop = viewModel::toggleRunwayAutoRotateBackdrop,
                    onPickCustomBackdrop = viewModel::setCustomBackdropUri,
                    onSetBackdropBlur = viewModel::setRunwayBackdropBlur,
                    onSetPeriod = viewModel::setRunwayPeriod,
                    onToggleBeforeAfterMonochrome = viewModel::toggleRunwayBeforeAfterMonochrome,
                    onJumpToCalendarDate = viewModel::openCalendarDate,
                    onInspectLookbookItem = viewModel::openLookbookCoverModal,
                    onDismissLookbookInspect = viewModel::dismissLookbookCoverModal,
                    onSaveLookCoverPoster = { item -> viewModel.saveRunwayStagePoster(item) },
                    onSavePoster = { viewModel.saveRunwayStagePoster(null) },
                    onRefreshWeatherMetadata = viewModel::enrichMissingRunwayMetadata
                )
            }
        }
    }

    state.editingCutoutTarget?.let { target ->
        CutoutBrushEditorModal(
            originalBitmap = target.originalBitmap,
            cutoutBitmap = target.cutoutBitmap,
            dateLabel = "${target.yearMonth.monthValue}월 ${target.day}일",
            isApplying = state.isApplyingManualErase,
            isPreparingAiSession = state.isPreparingAiSession,
            aiModelProgress = state.aiEditModelProgress,
            aiEditError = state.aiEditError,
            aiPreviewMatte = state.aiPreviewMatte,
            aiPreviewWidth = state.aiPreviewWidth,
            aiPreviewHeight = state.aiPreviewHeight,
            isRunningAiTouch = state.isRunningAiTouch,
            onPrepareAiSession = viewModel::prepareSmartAiSession,
            onRunAiTouchStrokes = viewModel::runSmartAiTouchStrokes,
            onApplySmartAi = viewModel::applySmartAiCutout,
            onApplyManualErase = viewModel::applyManualCutoutErase,
            onDismiss = viewModel::dismissCutoutBrushEditor
        )
    }
}

@Composable
private fun WatercolorBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    barBg: Color = AppColors.CardBg,
    borderColor: Color = AppColors.BorderHairline,
    activeAccent: Color = AppColors.Terracotta,
    activeSoftBg: Color = AppColors.AccentSoft,
    inactiveInk: Color = AppColors.InkSecondary
) {
    val iconNames = mapOf(
        MainTab.CALENDAR to "nav_calendar",
        MainTab.CAMERA to "nav_camera",
        MainTab.IMPORT to "nav_import",
        MainTab.RUNWAY to "nav_runway",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = borderColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val active = tab == activeTab
                val resId = rememberDrawableId(iconNames[tab])
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) activeSoftBg else Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (resId != 0) {
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = tab.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .alpha(if (active) 1f else 0.62f)
                                )
                            }
                        }
                    }
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) activeAccent else inactiveInk
                    )
                }
            }
        }
    }
}
