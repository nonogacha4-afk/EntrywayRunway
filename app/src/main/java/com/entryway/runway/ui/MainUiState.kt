package com.entryway.runway.ui

import android.graphics.Bitmap
import com.entryway.runway.BuildConfig
import com.entryway.runway.data.CalendarThemeSpec
import com.entryway.runway.data.DefaultImportWindows
import com.entryway.runway.data.findCalendarTheme
import com.entryway.runway.data.ImportCandidate
import com.entryway.runway.data.ImportDatePreset
import com.entryway.runway.data.ImportWindow
import com.entryway.runway.data.MagazineEdition
import com.entryway.runway.data.MainTab
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.ReleaseInfo
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.data.RunwayPeriod
import com.entryway.runway.data.RunwayTransitionStyle
import com.entryway.runway.data.SeasonPreset
import com.entryway.runway.data.StageViewMode
import com.entryway.runway.data.WeatherType
import com.entryway.runway.data.seasonForYearMonth
import com.entryway.runway.domain.ClassifiedImportResult
import com.entryway.runway.domain.DownloadProgressSnapshot
import com.entryway.runway.media.CutoutMode
import com.entryway.runway.media.LocationWeatherInfo
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

data class BatchSavedItem(
    val candidate: ImportCandidate,
    val targetDate: LocalDate,
    val record: OutfitRecord
)

sealed interface BatchPhase {
    data class Processing(
        val index: Int,
        val total: Int,
        val current: ImportCandidate,
        val completedChips: List<String>
    ) : BatchPhase

    data class FailureChoice(
        val item: ImportCandidate,
        val targetDate: LocalDate,
        val completedChips: List<String>
    ) : BatchPhase

    data class Result(
        val saved: List<BatchSavedItem>,
        val unresolvedLines: List<String>
    ) : BatchPhase
}

data class CutoutEditTarget(
    val yearMonth: YearMonth,
    val day: Int,
    val originalBitmap: Bitmap,
    val cutoutBitmap: Bitmap,
    val fromImportBatch: Boolean,
    val isBatchFailure: Boolean = false
)

sealed interface BatchFailureResolution {
    data object Skip : BatchFailureResolution
    data object SaveOriginal : BatchFailureResolution
    data class ManualCutout(val bitmap: Bitmap) : BatchFailureResolution
}

private val MIN_YM: YearMonth = YearMonth.of(2026, 1)
private val MAX_YM: YearMonth = YearMonth.of(2030, 12)

internal fun clampYearMonth(ym: YearMonth): YearMonth = when {
    ym.isBefore(MIN_YM) -> MIN_YM
    ym.isAfter(MAX_YM) -> MAX_YM
    else -> ym
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val release: ReleaseInfo) : UpdateUiState
    data class Downloading(val release: ReleaseInfo, val snapshot: DownloadProgressSnapshot) : UpdateUiState {
        val progress: Float get() = snapshot.fraction
    }
    data class ReadyToInstall(val release: ReleaseInfo, val apkFile: File) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

enum class CalendarBgMode(val label: String) {
    RANDOM("랜덤 모드"),
    PINNED("지정 모드")
}

data class MainUiState(
    val activeTab: MainTab = MainTab.CALENDAR,
    val activeYearMonth: YearMonth = clampYearMonth(YearMonth.now()),
    val calendarThemeId: String = "doodle",
    val calendarBgMode: CalendarBgMode = CalendarBgMode.PINNED,
    val isStageCutoutStylized: Boolean = false,
    val isStylizingStageCutout: Boolean = false,
    val styledStageBitmap: Bitmap? = null,
    val weatherType: WeatherType = seasonForYearMonth(clampYearMonth(YearMonth.now())).defaultWeather,
    val selectedDayWeather: LocationWeatherInfo? = null,
    val stageWeatherOverrideKey: String? = null,
    val stageMode: StageViewMode = StageViewMode.SINGLE,
    val selectedDay: Int = LocalDate.now().dayOfMonth,
    val recordsByMonth: Map<String, Map<Int, OutfitRecord>> = emptyMap(),
    val justLandedDay: Int? = null,
    val pendingDeleteDay: Int? = null,
    val calendarToast: String? = null,
    val canUndo: Boolean = false,
    // Camera
    val ghostOn: Boolean = true,
    val guidesOn: Boolean = true,
    val ghostAlpha: Float = 0.24f,
    val timerOn: Boolean = false,
    val pendingCameraTargetDate: LocalDate? = null,
    val pendingCapture: Bitmap? = null,
    val isCapturingCutout: Boolean = false,
    val captureCutoutError: String? = null,
    // Background Cutout on Calendar
    val bgCutoutMonthKey: String? = null,
    val bgCutoutDay: Int? = null,
    val bgCutoutPreviewBitmap: Bitmap? = null,
    val bgCutoutMinimized: Boolean = false,
    val bgCutoutTitle: String = "",
    val bgCutoutFailedDate: LocalDate? = null,
    val bgCutoutFailedOriginalPath: String? = null,
    val bgCutoutFailedTimeLabel: String? = null,
    val bgCutoutErrorMessage: String? = null,
    // Smart / Manual Cutout Editor
    val editingCutoutTarget: CutoutEditTarget? = null,
    val isApplyingManualErase: Boolean = false,
    val isPreparingAiSession: Boolean = false,
    val aiEditModelProgress: Float? = null,
    val aiEditError: String? = null,
    val aiPreviewMatte: FloatArray? = null,
    val aiPreviewWidth: Int = 0,
    val aiPreviewHeight: Int = 0,
    val isRunningAiTouch: Boolean = false,
    // Import
    val hasGalleryPermission: Boolean = false,
    val datePresets: List<ImportDatePreset> = emptyList(),
    val datePresetId: String = "7d",
    val dateStart: LocalDate = LocalDate.now().minusDays(6),
    val dateEnd: LocalDate = LocalDate.now(),
    val windowIdx: Int = 0,
    val rawCandidates: List<ImportCandidate> = emptyList(),
    val unselectedCandidateIds: Set<String> = emptySet(),
    val sameDayChoices: Map<LocalDate, String> = emptyMap(),
    val replaceExistingDates: Set<LocalDate> = emptySet(),
    val undatedAssignments: Map<String, LocalDate> = emptyMap(),
    val outOfWindowExpanded: Boolean = false,
    val classifiedImport: ClassifiedImportResult = ClassifiedImportResult(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
    val batchPhase: BatchPhase? = null,
    // Runway 2.1
    val runwayMode: RunwayMode = RunwayMode.GROWTH,
    val runwayEdition: MagazineEdition = MagazineEdition.VOGUE,
    val runwayBackdropId: String = "vogue_1",
    val runwayAutoRotateBackdrop: Boolean = true,
    val runwayTransition: RunwayTransitionStyle = RunwayTransitionStyle.DISSOLVE,
    val runwayBackdropBlurDp: Float = 2.4f,
    val runwayPeriod: RunwayPeriod = RunwayPeriod.MONTH,
    val runwayBeforeAfterMonochrome: Boolean = true,
    val runwayLookbookInspectItem: RunwayLookItem? = null,
    val customBackdropUri: String? = null,
    val runwaySlideIdx: Int = 0,
    val runwayPlaying: Boolean = true,
    val runwayShutterSoundEnabled: Boolean = false,
    val runwayToast: String? = null,
    // Cutout Engine (Quality RMBG-1.4 / Speed ML Kit Subject Segmentation + Paper Sticker Border)
    val cutoutMode: CutoutMode = CutoutMode.QUALITY,
    val stickerBorderEnabled: Boolean = true,
    val isCutoutModelReady: Boolean = false,
    val cutoutModelProgress: Float? = null,
    val cutoutModelError: String? = null,
    // In-App Updater
    val currentAppVersion: String = BuildConfig.VERSION_NAME,
    val updateState: UpdateUiState = UpdateUiState.Idle
) {
    val currentSeason: SeasonPreset get() = seasonForYearMonth(activeYearMonth)
    val currentCalendarTheme: CalendarThemeSpec get() = findCalendarTheme(calendarThemeId)
    val currentMonthKey: String get() = activeYearMonth.toString()
    val currentRecords: Map<Int, OutfitRecord> get() = recordsByMonth[currentMonthKey].orEmpty()
    val currentWindow: ImportWindow get() = DefaultImportWindows[windowIdx]

    fun allChronologicalLooks(): List<RunwayLookItem> {
        return recordsByMonth.toSortedMap().flatMap { (ymKey, map) ->
            val ym = runCatching { YearMonth.parse(ymKey) }.getOrElse { activeYearMonth }
            map.values.sortedBy { it.day }.map { RunwayLookItem(ym, it) }
        }
    }

    fun runwayShowItems(): List<RunwayLookItem> {
        val monthItems = currentRecords.values.sortedBy { it.day }.map {
            RunwayLookItem(activeYearMonth, it)
        }
        val allItems by lazy { allChronologicalLooks() }
        return when (runwayPeriod) {
            RunwayPeriod.WEEK -> (if (monthItems.isNotEmpty()) monthItems else allItems).takeLast(7)
            RunwayPeriod.MONTH -> monthItems
            RunwayPeriod.ALL -> allItems
        }
    }

    fun growthLineup(): List<Pair<String, OutfitRecord>> {
        val currentYear = activeYearMonth.year
        val month = activeYearMonth.monthValue
        val yearlyMatches = (currentYear - 4..currentYear).mapNotNull { yr ->
            val key = "%04d-%02d".format(yr, month)
            val rec = recordsByMonth[key]?.get(selectedDay) ?: recordsByMonth[key]?.values?.maxByOrNull { it.day }
            rec?.let { "%02d".format(yr % 100) to it }
        }
        if (yearlyMatches.size >= 2) return yearlyMatches

        // If only current year has records, show chronological highlights from saved days
        return currentRecords.values.sortedBy { it.day }.takeLast(5).map { rec ->
            "${rec.day}일" to rec
        }
    }

    fun confirmedImportItems(): List<Pair<ImportCandidate, LocalDate>> {
        val out = mutableListOf<Pair<ImportCandidate, LocalDate>>()
        classifiedImport.readyItems.forEach { c ->
            if (!unselectedCandidateIds.contains(c.id) && c.date != null) {
                out.add(c to c.date)
            }
        }
        classifiedImport.existingConflicts.forEach { conflict ->
            if (conflict.replaceWithNew) {
                out.add(conflict.candidate to conflict.date)
            }
        }
        classifiedImport.undatedItems.forEach { u ->
            if (u.assignedDate != null) {
                out.add(u.candidate to u.assignedDate)
            }
        }
        return out
    }
}
