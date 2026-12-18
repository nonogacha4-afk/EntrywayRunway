package com.entryway.runway.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.entryway.runway.data.MagazineEdition
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.data.RunwayPeriod
import com.entryway.runway.data.StageViewMode
import com.entryway.runway.media.CutoutMode
import java.time.LocalDate
import java.time.YearMonth

/**
 * Narrow interface bundling all Calendar screen user callbacks behind one immutable seam.
 */
@Immutable
data class CalendarActions(
    val onStepSeason: (Int) -> Unit,
    val onSelectYearMonth: (YearMonth) -> Unit,
    val onCycleWeather: () -> Unit,
    val onSetStageMode: (StageViewMode) -> Unit,
    val onSelectDay: (Int) -> Unit,
    val onRequestDeleteDay: (Int) -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissDelete: () -> Unit,
    val onMoveOrSwapDay: (Int, Int) -> Unit,
    val onDeleteViaDropZone: (Int) -> Unit,
    val onUndo: () -> Unit,
    val onCheckUpdate: () -> Unit,
    val onInstallUpdate: () -> Unit,
    val onCancelUpdateDownload: () -> Unit,
    val onToggleStickerBorder: () -> Unit,
    val onToggleRunwayShutterSound: () -> Unit,
    val onSetCutoutMode: (CutoutMode) -> Unit,
    val onPreDownloadCutoutModel: () -> Unit,
    val onImportPhotoForDate: (LocalDate, Uri) -> Unit,
    val onOpenCameraForDate: (LocalDate) -> Unit,
    val onConfirmBgCutoutOriginal: () -> Unit,
    val onDismissBgCutoutFailure: () -> Unit,
    val onRefineDayCutout: (Int) -> Unit,
    val onOpenBrushEditor: (YearMonth, Int) -> Unit,
    val onMinimizeBgCutout: () -> Unit,
    val onRefreshCalendarWeather: () -> Unit,
    val onToggleStageCutoutStyle: (Int) -> Unit,
    val onShareMonthlyPoster: ((Uri) -> Unit) -> Unit,
    val onExportStageSnapshot: (Bitmap, (Uri) -> Unit) -> Unit,
    val onSetCalendarBgMode: (CalendarBgMode) -> Unit,
    val onSelectCalendarTheme: (String) -> Unit
)

/**
 * Narrow interface bundling all Runway screen user callbacks behind one immutable seam.
 */
@Immutable
data class RunwayActions(
    val onSetRunwayMode: (RunwayMode) -> Unit,
    val onSelectEdition: (MagazineEdition) -> Unit,
    val onSelectBackdrop: (String) -> Unit,
    val onToggleAutoRotateBackdrop: () -> Unit,
    val onPickCustomBackdrop: (Uri) -> Unit,
    val onSetBackdropBlur: (Float) -> Unit,
    val onSetPeriod: (RunwayPeriod) -> Unit,
    val onToggleBeforeAfterMonochrome: () -> Unit,
    val onJumpToCalendarDate: (YearMonth, Int) -> Unit,
    val onInspectLookbookItem: (RunwayLookItem) -> Unit,
    val onDismissLookbookInspect: () -> Unit,
    val onSaveLookCoverPoster: (RunwayLookItem) -> Unit,
    val onSavePoster: () -> Unit,
    val onRefreshWeatherMetadata: () -> Unit
)

fun MainViewModel.toCalendarActions(): CalendarActions = CalendarActions(
    onStepSeason = ::stepMonth,
    onSelectYearMonth = ::selectYearMonth,
    onCycleWeather = ::cycleWeather,
    onSetStageMode = ::setStageMode,
    onSelectDay = ::selectDay,
    onRequestDeleteDay = ::requestDeleteDay,
    onConfirmDelete = ::confirmDeletePendingDay,
    onDismissDelete = ::dismissDeleteModal,
    onMoveOrSwapDay = ::moveOrSwapDay,
    onDeleteViaDropZone = ::deleteDayWithUndo,
    onUndo = ::undoCalendarAction,
    onCheckUpdate = { checkForAppUpdate(silent = false) },
    onInstallUpdate = ::downloadAndInstallUpdate,
    onCancelUpdateDownload = ::cancelAppUpdateDownload,
    onToggleStickerBorder = ::toggleStickerBorder,
    onToggleRunwayShutterSound = ::toggleRunwayShutterSound,
    onSetCutoutMode = ::setCutoutMode,
    onPreDownloadCutoutModel = ::preDownloadCutoutModel,
    onImportPhotoForDate = ::importSinglePhotoForDate,
    onOpenCameraForDate = ::openCameraForDate,
    onConfirmBgCutoutOriginal = ::confirmBgCutoutSaveOriginal,
    onDismissBgCutoutFailure = ::dismissBgCutoutFailure,
    onRefineDayCutout = ::refineExistingCutout,
    onOpenBrushEditor = { ym, day -> openCutoutBrushEditor(ym, day, fromImportBatch = false) },
    onMinimizeBgCutout = ::minimizeBgCutoutModal,
    onRefreshCalendarWeather = ::refreshCalendarSelectedDayWeather,
    onToggleStageCutoutStyle = ::toggleStageCutoutStyle,
    onShareMonthlyPoster = ::exportAndShareMonthlyPoster,
    onExportStageSnapshot = ::exportStageSnapshot,
    onSetCalendarBgMode = ::setCalendarBgMode,
    onSelectCalendarTheme = ::selectCalendarTheme
)

fun MainViewModel.toRunwayActions(): RunwayActions = RunwayActions(
    onSetRunwayMode = ::setRunwayMode,
    onSelectEdition = ::selectRunwayEdition,
    onSelectBackdrop = ::selectRunwayBackdrop,
    onToggleAutoRotateBackdrop = ::toggleRunwayAutoRotateBackdrop,
    onPickCustomBackdrop = ::setCustomBackdropUri,
    onSetBackdropBlur = ::setRunwayBackdropBlur,
    onSetPeriod = ::setRunwayPeriod,
    onToggleBeforeAfterMonochrome = ::toggleRunwayBeforeAfterMonochrome,
    onJumpToCalendarDate = ::openCalendarDate,
    onInspectLookbookItem = ::openLookbookCoverModal,
    onDismissLookbookInspect = ::dismissLookbookCoverModal,
    onSaveLookCoverPoster = { item -> saveRunwayStagePoster(item) },
    onSavePoster = { saveRunwayStagePoster(null) },
    onRefreshWeatherMetadata = ::enrichMissingRunwayMetadata
)
