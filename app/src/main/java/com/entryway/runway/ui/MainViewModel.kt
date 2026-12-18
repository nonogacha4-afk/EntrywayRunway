package com.entryway.runway.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.entryway.runway.data.AppUpdater
import com.entryway.runway.data.CalendarThemeCatalog
import com.entryway.runway.data.DefaultImportWindows
import com.entryway.runway.data.findCalendarTheme
import com.entryway.runway.data.DefaultRunwayBackdrops
import com.entryway.runway.data.ImportCandidate
import com.entryway.runway.data.ImportDatePreset
import com.entryway.runway.data.MagazineEdition
import com.entryway.runway.data.MainTab
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.OutfitRepository
import com.entryway.runway.data.ReleaseInfo
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.data.RunwayPeriod
import com.entryway.runway.data.SaveType
import com.entryway.runway.data.StageViewMode
import com.entryway.runway.data.WeatherType
import com.entryway.runway.data.seasonForYearMonth
import com.entryway.runway.domain.DownloadProgressSnapshot
import com.entryway.runway.domain.ImportClassifier
import com.entryway.runway.media.CutoutMode
import com.entryway.runway.media.GalleryScanner
import com.entryway.runway.media.LocationWeatherInfo
import com.entryway.runway.media.LocationWeatherService
import com.entryway.runway.media.ManualEraseStroke
import com.entryway.runway.media.MonthlyPosterExporter
import com.entryway.runway.media.Sam2CutoutSession
import com.entryway.runway.media.SmartTouchStroke
import com.entryway.runway.media.SubjectCutoutEngine
import com.entryway.runway.media.ThemeCutoutStylizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.coroutines.resume
import com.entryway.runway.media.RunwayPosterRenderer

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = OutfitRepository(application)
    private val scanner = GalleryScanner(application)
    private val locationWeatherService = LocationWeatherService(application)
    private val cutoutStylizer = ThemeCutoutStylizer(application)
    private val prefs = application.getSharedPreferences("entryway_prefs", Context.MODE_PRIVATE)
    private val savedBgMode = CalendarBgMode.entries.firstOrNull {
        it.name == prefs.getString("calendar_bg_mode", CalendarBgMode.PINNED.name)
    } ?: CalendarBgMode.PINNED
    private val savedThemeId = prefs.getString("calendar_pinned_theme_id", "doodle")
        ?.takeIf { id -> CalendarThemeCatalog.any { it.id == id } } ?: "doodle"

    private val today = LocalDate.now()
    private val shortFmt = DateTimeFormatter.ofPattern("MM.dd")
    private val defaultPresets = listOf(
        ImportDatePreset("7d", "최근 7일", today.minusDays(6), today, "${today.minusDays(6).format(shortFmt)}–${today.format(shortFmt)}"),
        ImportDatePreset("14d", "최근 14일", today.minusDays(13), today, "${today.minusDays(13).format(shortFmt)}–${today.format(shortFmt)}"),
        ImportDatePreset("month", "이번 달 (${today.monthValue}월)", today.withDayOfMonth(1), today, "${today.withDayOfMonth(1).format(shortFmt)}–${today.format(shortFmt)}"),
        ImportDatePreset("30d", "최근 30일", today.minusDays(29), today, "${today.minusDays(29).format(shortFmt)}–${today.format(shortFmt)}"),
    )

    private fun pickRandomThemeId(excludeId: String? = null): String =
        CalendarThemeCatalog.filter { it.id != excludeId }.ifEmpty { CalendarThemeCatalog }.random().id

    private fun nextCalendarThemeId(st: MainUiState): String =
        if (st.calendarBgMode == CalendarBgMode.RANDOM) pickRandomThemeId(st.calendarThemeId) else st.calendarThemeId

    private val _uiState = MutableStateFlow(
        MainUiState(
            calendarThemeId = savedThemeId,
            calendarBgMode = savedBgMode,
            datePresets = defaultPresets,
            dateStart = today.minusDays(6),
            dateEnd = today,
            isCutoutModelReady = SubjectCutoutEngine.isModelDownloaded(application)
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var undoRecordsSnapshot: Map<String, Map<Int, OutfitRecord>>? = null
    private var undoSelectedDay: Int = today.dayOfMonth
    private var toastJob: Job? = null
    private var runwayJob: Job? = null
    private var prepareAiJob: Job? = null
    private var smartTouchJob: Job? = null
    private var sam2Session: Sam2CutoutSession? = null
    private var failureContinuation: ((BatchFailureResolution) -> Unit)? = null
    private var metadataBackfillRunning = false
    private var calendarWeatherJob: Job? = null
    private var stylizeJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var lastAvailableRelease: ReleaseInfo? = null

    init {
        viewModelScope.launch {
            val loaded = repository.loadRecordsByMonth()
            _uiState.update { s ->
                s.copy(recordsByMonth = loaded).withReclassifiedImport()
            }
            refreshCalendarSelectedDayWeather()
            enrichMissingRunwayMetadata()
            checkForAppUpdate(silent = true)
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { cur ->
            cur.copy(
                activeTab = tab,
                pendingCameraTargetDate = if (tab == MainTab.CAMERA) cur.pendingCameraTargetDate else null
            )
        }
        runwayJob?.cancel()
        if (tab == MainTab.RUNWAY) {
            enrichMissingRunwayMetadata()
        } else if (tab == MainTab.CALENDAR) {
            refreshCalendarSelectedDayWeather()
        }
    }

    fun openCameraForDate(date: LocalDate?) {
        runwayJob?.cancel()
        _uiState.update {
            it.copy(
                activeTab = MainTab.CAMERA,
                pendingCameraTargetDate = date,
                pendingCapture = null,
                isCapturingCutout = false,
                captureCutoutError = null
            )
        }
    }

    // ==========================================
    // CALENDAR ACTIONS
    // ==========================================

    fun stepMonth(delta: Int) {
        stylizeJob?.cancel()
        _uiState.update { st ->
            val nextYm = clampYearMonth(st.activeYearMonth.plusMonths(delta.toLong()))
            if (nextYm == st.activeYearMonth) return@update st
            val nextSeason = seasonForYearMonth(nextYm)
            val nowYm = YearMonth.now()
            val defaultSel = if (nextYm == nowYm) LocalDate.now().dayOfMonth else 1
            st.copy(
                activeYearMonth = nextYm,
                calendarThemeId = nextCalendarThemeId(st),
                weatherType = nextSeason.defaultWeather,
                stageWeatherOverrideKey = null,
                selectedDay = defaultSel.coerceAtMost(nextSeason.daysInMonth),
                isStageCutoutStylized = false,
                isStylizingStageCutout = false,
                styledStageBitmap = null
            ).withReclassifiedImport()
        }
        refreshCalendarSelectedDayWeather()
    }

    fun selectYearMonth(targetYm: YearMonth) {
        stylizeJob?.cancel()
        _uiState.update { st ->
            val nextYm = clampYearMonth(targetYm)
            val nextSeason = seasonForYearMonth(nextYm)
            val nowYm = YearMonth.now()
            val defaultSel = if (nextYm == nowYm) LocalDate.now().dayOfMonth else 1
            st.copy(
                activeYearMonth = nextYm,
                calendarThemeId = nextCalendarThemeId(st),
                weatherType = nextSeason.defaultWeather,
                stageWeatherOverrideKey = null,
                selectedDay = defaultSel.coerceAtMost(nextSeason.daysInMonth),
                isStageCutoutStylized = false,
                isStylizingStageCutout = false,
                styledStageBitmap = null
            ).withReclassifiedImport()
        }
        refreshCalendarSelectedDayWeather()
    }

    fun cycleWeather() {
        val order = listOf("sun", "cloud", "rain", "snow")
        _uiState.update { st ->
            val rec = st.currentRecords[st.selectedDay]
            val currentKey = st.stageWeatherOverrideKey
                ?: rec?.weatherKey
                ?: st.selectedDayWeather?.weatherKey
                ?: when (st.weatherType) {
                    WeatherType.RAIN -> "rain"
                    WeatherType.SNOW -> "snow"
                    WeatherType.CLEAR, WeatherType.BLOSSOM -> "sun"
                }
            val nextKey = order[(order.indexOf(currentKey).coerceAtLeast(0) + 1) % order.size]
            val nextType = when (nextKey) {
                "rain" -> WeatherType.RAIN
                "snow" -> WeatherType.SNOW
                else -> WeatherType.CLEAR
            }
            st.copy(
                weatherType = nextType,
                stageWeatherOverrideKey = nextKey
            )
        }
    }

    fun setStageMode(mode: StageViewMode) {
        _uiState.update { it.copy(stageMode = mode) }
    }

    fun selectDay(day: Int) {
        stylizeJob?.cancel()
        _uiState.update {
            it.copy(
                selectedDay = day,
                stageWeatherOverrideKey = null,
                calendarThemeId = nextCalendarThemeId(it),
                isStageCutoutStylized = false,
                isStylizingStageCutout = false,
                styledStageBitmap = null
            )
        }
        refreshCalendarSelectedDayWeather()
    }

    fun toggleStageCutoutStyle(bgDrawableResId: Int) {
        val st = _uiState.value
        if (st.isStageCutoutStylized) {
            stylizeJob?.cancel()
            _uiState.update {
                it.copy(
                    isStageCutoutStylized = false,
                    isStylizingStageCutout = false,
                    styledStageBitmap = null
                )
            }
            return
        }
        val records = st.currentRecords
        val heroRecord = records[st.selectedDay] ?: records.toSortedMap().values.lastOrNull() ?: return
        val reqDay = st.selectedDay
        val reqThemeId = st.calendarThemeId
        val reqPath = heroRecord.cutoutPath ?: heroRecord.originalPath ?: return

        stylizeJob?.cancel()
        _uiState.update { it.copy(isStylizingStageCutout = true) }
        stylizeJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                cutoutStylizer.stylize(heroRecord, reqThemeId, bgDrawableResId)
            }
            _uiState.update { cur ->
                val curRec = cur.currentRecords[cur.selectedDay] ?: cur.currentRecords.toSortedMap().values.lastOrNull()
                val curPath = curRec?.cutoutPath ?: curRec?.originalPath
                if (cur.selectedDay != reqDay || cur.calendarThemeId != reqThemeId || curPath != reqPath) {
                    cur
                } else {
                    cur.copy(
                        isStylizingStageCutout = false,
                        isStageCutoutStylized = result != null,
                        styledStageBitmap = result
                    )
                }
            }
        }
    }

    fun refreshCalendarSelectedDayWeather() {
        calendarWeatherJob?.cancel()
        val st = _uiState.value
        val ym = st.activeYearMonth
        val day = st.selectedDay
        val date = runCatching { ym.atDay(day) }.getOrNull() ?: return
        val existing = st.currentRecords[day]

        if (existing?.weatherKey != null && existing.tempC != null) {
            _uiState.update { cur ->
                cur.copy(
                    selectedDayWeather = LocationWeatherInfo(
                        locationLabel = existing.locationLabel,
                        weatherKey = existing.weatherKey,
                        weatherLabel = existing.weatherLabel,
                        tempC = existing.tempC
                    ),
                    weatherType = weatherTypeFor(existing.weatherKey, ym.monthValue)
                )
            }
            return
        }

        calendarWeatherJob = viewModelScope.launch {
            val info = locationWeatherService.resolveForDate(date, null)
            _uiState.update { cur ->
                if (cur.activeYearMonth != ym || cur.selectedDay != day) cur
                else cur.copy(
                    selectedDayWeather = info,
                    weatherType = if (info.weatherKey != null) weatherTypeFor(info.weatherKey, ym.monthValue) else cur.weatherType
                )
            }
            if (existing != null && (info.weatherKey != null || info.locationLabel != null)) {
                applyMetadataUpdate(ym.toString(), day, info)
            }
        }
    }

    private fun weatherTypeFor(weatherKey: String?, monthValue: Int): WeatherType = when (weatherKey) {
        "rain" -> WeatherType.RAIN
        "snow" -> WeatherType.SNOW
        else -> if (monthValue in 3..5) WeatherType.BLOSSOM else WeatherType.CLEAR
    }

    fun requestDeleteDay(day: Int) {
        if (_uiState.value.currentRecords.containsKey(day)) {
            _uiState.update { it.copy(pendingDeleteDay = day) }
        }
    }

    fun dismissDeleteModal() {
        _uiState.update { it.copy(pendingDeleteDay = null) }
    }

    fun confirmDeletePendingDay() {
        val day = _uiState.value.pendingDeleteDay ?: return
        _uiState.update { it.copy(pendingDeleteDay = null) }
        deleteDayWithUndo(day)
    }

    fun deleteDayWithUndo(day: Int) {
        val st = _uiState.value
        val monthKey = st.currentMonthKey
        val season = st.currentSeason
        val currentMap = st.currentRecords
        if (!currentMap.containsKey(day)) return

        undoRecordsSnapshot = st.recordsByMonth
        undoSelectedDay = st.selectedDay

        val updatedDayMap = currentMap.toMutableMap().apply { remove(day) }
        val nextSelected = if (st.selectedDay == day) {
            updatedDayMap.keys.maxOrNull() ?: day
        } else st.selectedDay

        val updatedAll = st.recordsByMonth.toMutableMap().apply {
            put(monthKey, updatedDayMap)
        }
        _uiState.update {
            it.copy(
                recordsByMonth = updatedAll,
                selectedDay = nextSelected,
                canUndo = true
            ).withReclassifiedImport()
        }
        viewModelScope.launch { repository.persistAll(updatedAll) }
        showCalendarToast("${season.monthNum}월 ${day}일 기록을 삭제했어요")
    }

    fun moveOrSwapDay(sourceDay: Int, targetDay: Int) {
        if (sourceDay == targetDay) return
        val st = _uiState.value
        val monthKey = st.currentMonthKey
        val season = st.currentSeason
        val currentMap = st.currentRecords
        val srcRecord = currentMap[sourceDay] ?: return
        if (targetDay !in 1..season.daysInMonth) return

        undoRecordsSnapshot = st.recordsByMonth
        undoSelectedDay = st.selectedDay

        val updatedDayMap = currentMap.toMutableMap()
        val targetExisting = updatedDayMap[targetDay]
        val toastMsg: String
        if (targetExisting != null) {
            updatedDayMap[sourceDay] = targetExisting.copy(day = sourceDay)
            updatedDayMap[targetDay] = srcRecord.copy(day = targetDay)
            toastMsg = "${season.monthNum}월 ${sourceDay}일 ↔ ${targetDay}일 자리를 바꿨어요"
        } else {
            updatedDayMap.remove(sourceDay)
            updatedDayMap[targetDay] = srcRecord.copy(day = targetDay)
            toastMsg = "${season.monthNum}월 ${sourceDay}일 → ${targetDay}일로 옮겼어요"
        }

        val updatedAll = st.recordsByMonth.toMutableMap().apply {
            put(monthKey, updatedDayMap)
        }
        _uiState.update {
            it.copy(
                recordsByMonth = updatedAll,
                selectedDay = targetDay,
                justLandedDay = targetDay,
                canUndo = true
            ).withReclassifiedImport()
        }
        viewModelScope.launch {
            repository.persistAll(updatedAll)
            delay(450)
            _uiState.update { it.copy(justLandedDay = null) }
        }
        showCalendarToast(toastMsg)
    }

    fun undoCalendarAction() {
        val snap = undoRecordsSnapshot ?: return
        val restoredDay = undoSelectedDay
        undoRecordsSnapshot = null
        toastJob?.cancel()
        _uiState.update {
            it.copy(
                recordsByMonth = snap,
                selectedDay = restoredDay,
                calendarToast = null,
                canUndo = false
            ).withReclassifiedImport()
        }
        viewModelScope.launch { repository.persistAll(snap) }
    }

    private fun showCalendarToast(msg: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(calendarToast = msg) }
        toastJob = viewModelScope.launch {
            delay(4200)
            _uiState.update { it.copy(calendarToast = null, canUndo = false) }
            undoRecordsSnapshot = null
        }
    }

    // ==========================================
    // CAMERA ACTIONS (CameraX + ML Kit Cutout)
    // ==========================================

    fun toggleGhost() = _uiState.update { it.copy(ghostOn = !it.ghostOn) }
    fun toggleGuides() = _uiState.update { it.copy(guidesOn = !it.guidesOn) }
    fun setGhostAlpha(alpha: Float) = _uiState.update { it.copy(ghostAlpha = alpha.coerceIn(0.15f, 0.40f)) }
    fun toggleTimer() = _uiState.update { it.copy(timerOn = !it.timerOn) }

    fun onPhotoCaptured(bitmap: Bitmap) {
        _uiState.update {
            it.copy(pendingCapture = bitmap, isCapturingCutout = false, captureCutoutError = null)
        }
    }

    fun dismissCapturePreview() {
        _uiState.update {
            it.copy(pendingCapture = null, isCapturingCutout = false, captureCutoutError = null)
        }
    }

    fun saveCapturedPhoto(forceOriginal: Boolean = false) {
        val st0 = _uiState.value
        val bmp = st0.pendingCapture ?: return
        val targetDate = st0.pendingCameraTargetDate ?: LocalDate.now()
        val targetYm = clampYearMonth(YearMonth.from(targetDate))
        val targetDay = targetDate.dayOfMonth
        val monthKey = targetYm.toString()
        val nowTime = "%02d:%02d".format(LocalTime.now().hour, LocalTime.now().minute)
        val modelReady = SubjectCutoutEngine.isModelDownloadedForMode(getApplication(), st0.cutoutMode)

        if (!forceOriginal && (st0.cutoutMode == CutoutMode.SPEED || modelReady)) {
            // Fast B-plan UX: move directly to Calendar and complete cutout with scanning slot
            viewModelScope.launch {
                val origPath = repository.saveOriginalBitmap(bmp, "cam_${monthKey}_$targetDay")
                _uiState.update {
                    it.copy(
                        activeYearMonth = targetYm,
                        weatherType = seasonForYearMonth(targetYm).defaultWeather,
                        selectedDay = targetDay,
                        pendingCapture = null,
                        pendingCameraTargetDate = null,
                        isCapturingCutout = false,
                        captureCutoutError = null,
                        activeTab = MainTab.CALENDAR,
                        bgCutoutMonthKey = monthKey,
                        bgCutoutDay = targetDay,
                        bgCutoutPreviewBitmap = bmp,
                        bgCutoutMinimized = false,
                        bgCutoutTitle = "${targetDate.monthValue}월 ${targetDay}일 누끼 오리는 중",
                        bgCutoutFailedDate = null,
                        bgCutoutErrorMessage = null
                    )
                }

                val cutoutRes = SubjectCutoutEngine.extractForegroundCutout(
                    context = getApplication(),
                    source = bmp,
                    addStickerBorder = _uiState.value.stickerBorderEnabled,
                    mode = _uiState.value.cutoutMode,
                    onModelProgress = { prog ->
                        _uiState.update {
                            it.copy(
                                cutoutModelProgress = if (prog < 1f) prog else null,
                                isCutoutModelReady = prog >= 1f
                            )
                        }
                    }
                )
                if (cutoutRes.isFailure) {
                    val reason = cutoutRes.exceptionOrNull()?.message
                    _uiState.update {
                        it.copy(
                            bgCutoutMonthKey = null,
                            bgCutoutDay = null,
                            bgCutoutPreviewBitmap = null,
                            bgCutoutMinimized = false,
                            bgCutoutTitle = "",
                            cutoutModelProgress = null,
                            bgCutoutFailedDate = targetDate,
                            bgCutoutFailedOriginalPath = origPath,
                            bgCutoutFailedTimeLabel = nowTime,
                            bgCutoutErrorMessage = reason ?: "기기 내 누끼 분리에 실패했어요."
                        )
                    }
                    return@launch
                }

                val cutoutPath = repository.saveCutoutBitmap(cutoutRes.getOrThrow(), "cam_${monthKey}_$targetDay")
                val newRecord = OutfitRecord(targetDay, nowTime, SaveType.CUTOUT, cutoutPath = cutoutPath, originalPath = origPath)
                val cur = _uiState.value
                val updatedDayMap = cur.recordsByMonth[monthKey].orEmpty().toMutableMap().apply { put(targetDay, newRecord) }
                val updatedAll = cur.recordsByMonth.toMutableMap().apply { put(monthKey, updatedDayMap) }
                repository.persistAll(updatedAll)

                _uiState.update {
                    it.copy(
                        recordsByMonth = updatedAll,
                        selectedDay = targetDay,
                        justLandedDay = targetDay,
                        bgCutoutMonthKey = null,
                        bgCutoutDay = null,
                        bgCutoutPreviewBitmap = null,
                        bgCutoutMinimized = false,
                        bgCutoutTitle = ""
                    ).withReclassifiedImport()
                }
                showCalendarToast("${targetDate.monthValue}월 ${targetDay}일 스티커 완성!")
                enrichRecordMetadataAsync(monthKey, targetDay, null)
                delay(500)
                _uiState.update { it.copy(justLandedDay = null) }
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isCapturingCutout = true, captureCutoutError = null) }
            val origPath = repository.saveOriginalBitmap(bmp, "cam_${monthKey}_$targetDay")

            val newRecord: OutfitRecord = if (forceOriginal) {
                OutfitRecord(targetDay, nowTime, SaveType.ORIGINAL, originalPath = origPath)
            } else {
                val cutoutRes = SubjectCutoutEngine.extractForegroundCutout(
                    context = getApplication(),
                    source = bmp,
                    addStickerBorder = _uiState.value.stickerBorderEnabled,
                    mode = _uiState.value.cutoutMode,
                    onModelProgress = { prog ->
                        _uiState.update {
                            it.copy(
                                cutoutModelProgress = if (prog < 1f) prog else null,
                                isCutoutModelReady = prog >= 1f
                            )
                        }
                    }
                )
                if (cutoutRes.isFailure) {
                    val reason = cutoutRes.exceptionOrNull()?.message
                    _uiState.update {
                        it.copy(
                            isCapturingCutout = false,
                            cutoutModelProgress = null,
                            captureCutoutError = reason?.let { r -> "$r\n원본으로 저장할까요?" }
                                ?: "기기 내 누끼 분리에 실패했어요. 원본으로 저장할까요?"
                        )
                    }
                    return@launch
                }
                val cutoutPath = repository.saveCutoutBitmap(cutoutRes.getOrThrow(), "cam_${monthKey}_$targetDay")
                OutfitRecord(targetDay, nowTime, SaveType.CUTOUT, cutoutPath = cutoutPath, originalPath = origPath)
            }

            val st = _uiState.value
            val updatedDayMap = st.recordsByMonth[monthKey].orEmpty().toMutableMap().apply { put(targetDay, newRecord) }
            val updatedAll = st.recordsByMonth.toMutableMap().apply { put(monthKey, updatedDayMap) }
            repository.persistAll(updatedAll)

            _uiState.update {
                it.copy(
                    activeYearMonth = targetYm,
                    weatherType = seasonForYearMonth(targetYm).defaultWeather,
                    recordsByMonth = updatedAll,
                    selectedDay = targetDay,
                    justLandedDay = targetDay,
                    pendingCapture = null,
                    pendingCameraTargetDate = null,
                    isCapturingCutout = false,
                    captureCutoutError = null,
                    activeTab = MainTab.CALENDAR
                ).withReclassifiedImport()
            }
            enrichRecordMetadataAsync(monthKey, targetDay, null)
            delay(500)
            _uiState.update { it.copy(justLandedDay = null) }
        }
    }

    fun importSinglePhotoForDate(targetDate: LocalDate, uri: Uri) {
        val targetYm = clampYearMonth(YearMonth.from(targetDate))
        val monthKey = targetYm.toString()
        val day = targetDate.dayOfMonth

        viewModelScope.launch {
            val cand = withContext(Dispatchers.IO) { scanner.candidateFromUri(uri, "cal_${monthKey}_$day") }
            val bmp = scanner.loadBitmapFromUri(uri)
            if (bmp == null) {
                showCalendarToast("사진을 불러오지 못했어요. 다른 사진을 선택해 주세요.")
                return@launch
            }
            val origPath = repository.saveOriginalBitmap(bmp, "cal_${monthKey}_$day")
            val timeLabel = if (cand.date != null) cand.timeLabel else "%02d:%02d".format(LocalTime.now().hour, LocalTime.now().minute)

            _uiState.update {
                it.copy(
                    activeYearMonth = targetYm,
                    weatherType = seasonForYearMonth(targetYm).defaultWeather,
                    selectedDay = day,
                    bgCutoutMonthKey = monthKey,
                    bgCutoutDay = day,
                    bgCutoutPreviewBitmap = bmp,
                    bgCutoutMinimized = false,
                    bgCutoutTitle = "${targetDate.monthValue}월 ${day}일 누끼 오리는 중",
                    bgCutoutFailedDate = null,
                    bgCutoutErrorMessage = null
                )
            }

            val cutoutRes = SubjectCutoutEngine.extractForegroundCutout(
                context = getApplication(),
                source = bmp,
                addStickerBorder = _uiState.value.stickerBorderEnabled,
                mode = _uiState.value.cutoutMode,
                onModelProgress = { prog ->
                    _uiState.update {
                        it.copy(
                            cutoutModelProgress = if (prog < 1f) prog else null,
                            isCutoutModelReady = prog >= 1f
                        )
                    }
                }
            )
            if (cutoutRes.isFailure) {
                val reason = cutoutRes.exceptionOrNull()?.message
                _uiState.update {
                    it.copy(
                        bgCutoutMonthKey = null,
                        bgCutoutDay = null,
                        bgCutoutPreviewBitmap = null,
                        bgCutoutMinimized = false,
                        bgCutoutTitle = "",
                        cutoutModelProgress = null,
                        bgCutoutFailedDate = targetDate,
                        bgCutoutFailedOriginalPath = origPath,
                        bgCutoutFailedTimeLabel = timeLabel,
                        bgCutoutErrorMessage = reason ?: "기기 내 누끼 분리에 실패했어요."
                    )
                }
                return@launch
            }

            val cutoutPath = repository.saveCutoutBitmap(cutoutRes.getOrThrow(), "cal_${monthKey}_$day")
            val newRecord = OutfitRecord(day, timeLabel, SaveType.CUTOUT, cutoutPath = cutoutPath, originalPath = origPath)
            val cur = _uiState.value
            val updatedDayMap = cur.recordsByMonth[monthKey].orEmpty().toMutableMap().apply { put(day, newRecord) }
            val updatedAll = cur.recordsByMonth.toMutableMap().apply { put(monthKey, updatedDayMap) }
            repository.persistAll(updatedAll)

            _uiState.update {
                it.copy(
                    recordsByMonth = updatedAll,
                    selectedDay = day,
                    justLandedDay = day,
                    bgCutoutMonthKey = null,
                    bgCutoutDay = null,
                    bgCutoutPreviewBitmap = null,
                    bgCutoutMinimized = false,
                    bgCutoutTitle = ""
                ).withReclassifiedImport()
            }
            showCalendarToast("${targetDate.monthValue}월 ${day}일 스티커 완성!")
            enrichRecordMetadataAsync(monthKey, day, uri)
            delay(500)
            _uiState.update { it.copy(justLandedDay = null) }
        }
    }

    fun confirmBgCutoutSaveOriginal() {
        val st = _uiState.value
        val targetDate = st.bgCutoutFailedDate ?: return
        val origPath = st.bgCutoutFailedOriginalPath ?: return
        val timeLabel = st.bgCutoutFailedTimeLabel ?: "08:30"
        val monthKey = YearMonth.from(targetDate).toString()
        val day = targetDate.dayOfMonth

        val rec = OutfitRecord(day, timeLabel, SaveType.ORIGINAL, originalPath = origPath)
        val updatedDayMap = st.recordsByMonth[monthKey].orEmpty().toMutableMap().apply { put(day, rec) }
        val updatedAll = st.recordsByMonth.toMutableMap().apply { put(monthKey, updatedDayMap) }

        _uiState.update {
            it.copy(
                recordsByMonth = updatedAll,
                selectedDay = day,
                justLandedDay = day,
                bgCutoutFailedDate = null,
                bgCutoutFailedOriginalPath = null,
                bgCutoutFailedTimeLabel = null,
                bgCutoutErrorMessage = null
            ).withReclassifiedImport()
        }
        viewModelScope.launch {
            repository.persistAll(updatedAll)
            showCalendarToast("${targetDate.monthValue}월 ${day}일에 원본 사진으로 저장했어요")
            delay(450)
            _uiState.update { it.copy(justLandedDay = null) }
        }
    }

    fun dismissBgCutoutFailure() {
        _uiState.update {
            it.copy(
                bgCutoutFailedDate = null,
                bgCutoutFailedOriginalPath = null,
                bgCutoutFailedTimeLabel = null,
                bgCutoutErrorMessage = null
            )
        }
    }

    fun minimizeBgCutoutModal() {
        _uiState.update { it.copy(bgCutoutMinimized = true) }
    }

    fun refineExistingCutout(day: Int) {
        val st = _uiState.value
        val rec = st.currentRecords[day] ?: return
        val ym = st.activeYearMonth
        val monthKey = ym.toString()
        val sourcePath = rec.cutoutPath ?: rec.originalPath ?: return

        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(sourcePath) }
            if (bmp == null) {
                showCalendarToast("기존 이미지를 불러오지 못했어요.")
                return@launch
            }
            undoRecordsSnapshot = _uiState.value.recordsByMonth
            undoSelectedDay = _uiState.value.selectedDay

            _uiState.update {
                it.copy(
                    selectedDay = day,
                    bgCutoutMonthKey = monthKey,
                    bgCutoutDay = day,
                    bgCutoutPreviewBitmap = bmp,
                    bgCutoutMinimized = false,
                    bgCutoutTitle = "${ym.monthValue}월 ${day}일 추가 정밀 누끼 중"
                )
            }

            val cutoutRes = SubjectCutoutEngine.extractForegroundCutout(
                context = getApplication(),
                source = bmp,
                addStickerBorder = _uiState.value.stickerBorderEnabled,
                refinePass = true,
                mode = _uiState.value.cutoutMode,
                onModelProgress = { prog ->
                    _uiState.update {
                        it.copy(
                            cutoutModelProgress = if (prog < 1f) prog else null,
                            isCutoutModelReady = prog >= 1f
                        )
                    }
                }
            )
            if (cutoutRes.isFailure) {
                _uiState.update {
                    it.copy(
                        bgCutoutMonthKey = null,
                        bgCutoutDay = null,
                        bgCutoutPreviewBitmap = null,
                        bgCutoutMinimized = false,
                        bgCutoutTitle = "",
                        cutoutModelProgress = null
                    )
                }
                showCalendarToast("추가 누끼에서 배경 분리에 실패해 기존 이미지를 유지했어요.")
                return@launch
            }

            val refinedPath = repository.saveCutoutBitmap(cutoutRes.getOrThrow(), "ref_${monthKey}_$day")
            val updatedRec = rec.copy(saveType = SaveType.CUTOUT, cutoutPath = refinedPath)
            val cur = _uiState.value
            val updatedDayMap = cur.recordsByMonth[monthKey].orEmpty().toMutableMap().apply { put(day, updatedRec) }
            val updatedAll = cur.recordsByMonth.toMutableMap().apply { put(monthKey, updatedDayMap) }
            repository.persistAll(updatedAll)

            _uiState.update {
                it.copy(
                    recordsByMonth = updatedAll,
                    selectedDay = day,
                    justLandedDay = day,
                    canUndo = true,
                    bgCutoutMonthKey = null,
                    bgCutoutDay = null,
                    bgCutoutPreviewBitmap = null,
                    bgCutoutMinimized = false,
                    bgCutoutTitle = ""
                ).withReclassifiedImport()
            }
            showCalendarToast("${ym.monthValue}월 ${day}일 추가 누끼 완료! (되돌리기 가능)")
            delay(500)
            _uiState.update { it.copy(justLandedDay = null) }
        }
    }

    fun openCutoutBrushEditor(yearMonth: YearMonth, day: Int, fromImportBatch: Boolean = false) {
        val monthKey = yearMonth.toString()
        val rec = _uiState.value.recordsByMonth[monthKey]?.get(day) ?: return
        val cutoutPath = rec.cutoutPath ?: rec.originalPath ?: return
        val origPath = rec.originalPath ?: cutoutPath

        prepareAiJob?.cancel()
        smartTouchJob?.cancel()
        sam2Session?.close()
        sam2Session = null

        viewModelScope.launch {
            val (cutoutBmp, originalBmp) = withContext(Dispatchers.IO) {
                val cBmp = BitmapFactory.decodeFile(cutoutPath)
                val oBmp = if (origPath == cutoutPath) cBmp else (BitmapFactory.decodeFile(origPath) ?: cBmp)
                cBmp to oBmp
            }
            if (cutoutBmp == null || originalBmp == null) {
                showCalendarToast("편집할 이미지를 불러오지 못했어요.")
                return@launch
            }
            _uiState.update {
                it.copy(
                    editingCutoutTarget = CutoutEditTarget(
                        yearMonth = yearMonth,
                        day = day,
                        originalBitmap = originalBmp,
                        cutoutBitmap = cutoutBmp,
                        fromImportBatch = fromImportBatch,
                        isBatchFailure = false
                    ),
                    isApplyingManualErase = false,
                    isPreparingAiSession = false,
                    aiEditModelProgress = null,
                    aiEditError = null,
                    aiPreviewMatte = null,
                    aiPreviewWidth = 0,
                    aiPreviewHeight = 0,
                    isRunningAiTouch = false
                )
            }
        }
    }

    fun openBatchFailureSamEditor() {
        val failurePhase = _uiState.value.batchPhase as? BatchPhase.FailureChoice ?: return
        prepareAiJob?.cancel()
        smartTouchJob?.cancel()
        sam2Session?.close()
        sam2Session = null

        viewModelScope.launch {
            val bmp = scanner.loadBitmapFromUri(Uri.parse(failurePhase.item.contentUri))
            if (bmp == null) {
                showCalendarToast("원본 사진을 불러오지 못했어요.")
                return@launch
            }
            val ym = YearMonth.from(failurePhase.targetDate)
            _uiState.update {
                it.copy(
                    editingCutoutTarget = CutoutEditTarget(
                        yearMonth = ym,
                        day = failurePhase.targetDate.dayOfMonth,
                        originalBitmap = bmp,
                        cutoutBitmap = bmp,
                        fromImportBatch = true,
                        isBatchFailure = true
                    ),
                    isApplyingManualErase = false,
                    isPreparingAiSession = false,
                    aiEditModelProgress = null,
                    aiEditError = null,
                    aiPreviewMatte = null,
                    aiPreviewWidth = 0,
                    aiPreviewHeight = 0,
                    isRunningAiTouch = false
                )
            }
        }
    }

    fun dismissCutoutBrushEditor() {
        prepareAiJob?.cancel()
        smartTouchJob?.cancel()
        sam2Session?.close()
        sam2Session = null
        _uiState.update {
            it.copy(
                editingCutoutTarget = null,
                isApplyingManualErase = false,
                isPreparingAiSession = false,
                aiEditModelProgress = null,
                aiEditError = null,
                aiPreviewMatte = null,
                aiPreviewWidth = 0,
                aiPreviewHeight = 0,
                isRunningAiTouch = false
            )
        }
    }

    fun prepareSmartAiSession() {
        val target = _uiState.value.editingCutoutTarget ?: return
        if (sam2Session != null || prepareAiJob?.isActive == true) return
        prepareAiJob = viewModelScope.launch {
            getOrCreateSam2Session(target)
        }
    }

    private suspend fun getOrCreateSam2Session(target: CutoutEditTarget): Sam2CutoutSession? {
        sam2Session?.let { return it }
        _uiState.update { it.copy(isPreparingAiSession = true, aiEditError = null) }
        val res = SubjectCutoutEngine.openSam2Session(
            context = getApplication(),
            source = target.originalBitmap,
            onModelProgress = { prog ->
                _uiState.update { cur ->
                    cur.copy(aiEditModelProgress = if (prog < 1f) prog else null)
                }
            }
        )
        if (res.isFailure) {
            val msg = res.exceptionOrNull()?.message ?: "SAM 2.1 AI 모델을 준비하지 못했어요."
            _uiState.update {
                it.copy(
                    isPreparingAiSession = false,
                    aiEditModelProgress = null,
                    aiEditError = msg
                )
            }
            return null
        }
        val session = res.getOrThrow()
        sam2Session = session
        _uiState.update {
            it.copy(
                isPreparingAiSession = false,
                aiEditModelProgress = null,
                aiEditError = null
            )
        }
        return session
    }

    fun runSmartAiTouchStrokes(strokes: List<SmartTouchStroke>) {
        val target = _uiState.value.editingCutoutTarget ?: return
        smartTouchJob?.cancel()
        if (strokes.isEmpty()) {
            _uiState.update {
                it.copy(
                    aiPreviewMatte = null,
                    aiPreviewWidth = 0,
                    aiPreviewHeight = 0,
                    isRunningAiTouch = false,
                    aiEditError = null
                )
            }
            return
        }

        smartTouchJob = viewModelScope.launch {
            _uiState.update { it.copy(isRunningAiTouch = true, aiEditError = null) }
            prepareAiJob?.join()
            val session = getOrCreateSam2Session(target)
            if (session == null) {
                _uiState.update { it.copy(isRunningAiTouch = false) }
                return@launch
            }

            val maskRes = session.segmentPoints(strokes)
            if (maskRes.isFailure) {
                val msg = maskRes.exceptionOrNull()?.message ?: "AI 경계를 계산하지 못했어요."
                _uiState.update {
                    it.copy(
                        isRunningAiTouch = false,
                        aiEditError = msg
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    aiPreviewMatte = maskRes.getOrThrow(),
                    aiPreviewWidth = SubjectCutoutEngine.SAM21_MASK_SIZE,
                    aiPreviewHeight = SubjectCutoutEngine.SAM21_MASK_SIZE,
                    aiEditModelProgress = null,
                    aiEditError = null,
                    isRunningAiTouch = false
                )
            }
        }
    }

    fun applySmartAiCutout(eraseStrokes: List<ManualEraseStroke> = emptyList()) {
        val st = _uiState.value
        val target = st.editingCutoutTarget ?: return
        val rawMatte = st.aiPreviewMatte ?: return
        val session = sam2Session ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingManualErase = true, aiEditError = null) }
            val finalMatte = if (eraseStrokes.isEmpty()) {
                rawMatte
            } else {
                SubjectCutoutEngine.applyEraseStrokesToMatte(
                    matte = rawMatte,
                    matteW = st.aiPreviewWidth,
                    matteH = st.aiPreviewHeight,
                    eraseStrokes = eraseStrokes
                )
            }
            val cutoutRes = SubjectCutoutEngine.buildCutoutFromMatte(
                source = session.workingBitmap,
                matte = finalMatte,
                matteW = st.aiPreviewWidth,
                matteH = st.aiPreviewHeight,
                addStickerBorder = st.stickerBorderEnabled
            )
            if (cutoutRes.isFailure) {
                val msg = cutoutRes.exceptionOrNull()?.message ?: "선택한 피사체로 누끼를 만들지 못했어요."
                _uiState.update { it.copy(isApplyingManualErase = false, aiEditError = msg) }
                return@launch
            }
            val finalBmp = cutoutRes.getOrThrow()
            if (target.isBatchFailure) {
                dismissCutoutBrushEditor()
                val cont = failureContinuation
                failureContinuation = null
                cont?.invoke(BatchFailureResolution.ManualCutout(finalBmp))
            } else {
                commitEditedCutoutBitmap(target, finalBmp, "꾹 눌러 AI 누끼를 깔끔하게 완성했어요!")
            }
        }
    }

    fun applyManualCutoutErase(strokes: List<ManualEraseStroke>) {
        val target = _uiState.value.editingCutoutTarget ?: return
        if (strokes.isEmpty()) {
            dismissCutoutBrushEditor()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingManualErase = true) }
            val eraseRes = SubjectCutoutEngine.applyManualEraseStrokes(target.cutoutBitmap, strokes)
            if (eraseRes.isFailure) {
                _uiState.update {
                    it.copy(
                        isApplyingManualErase = false,
                        aiEditError = eraseRes.exceptionOrNull()?.message ?: "표시한 부분을 지우지 못했어요."
                    )
                }
                return@launch
            }
            val finalBmp = eraseRes.getOrThrow()
            if (target.isBatchFailure) {
                dismissCutoutBrushEditor()
                val cont = failureContinuation
                failureContinuation = null
                cont?.invoke(BatchFailureResolution.ManualCutout(finalBmp))
            } else {
                commitEditedCutoutBitmap(target, finalBmp, "표시한 부분을 깔끔하게 지웠어요!")
            }
        }
    }

    private suspend fun commitEditedCutoutBitmap(
        target: CutoutEditTarget,
        editedBmp: Bitmap,
        toastMessage: String
    ) {
        val monthKey = target.yearMonth.toString()
        val cur = _uiState.value
        val existingRec = cur.recordsByMonth[monthKey]?.get(target.day)
        if (existingRec == null) {
            dismissCutoutBrushEditor()
            return
        }

        undoRecordsSnapshot = cur.recordsByMonth
        undoSelectedDay = cur.selectedDay

        val newCutoutPath = repository.saveCutoutBitmap(editedBmp, "sam_${monthKey}_${target.day}")
        val updatedRec = existingRec.copy(saveType = SaveType.CUTOUT, cutoutPath = newCutoutPath)
        val updatedDayMap = cur.recordsByMonth[monthKey].orEmpty().toMutableMap().apply { put(target.day, updatedRec) }
        val updatedAll = cur.recordsByMonth.toMutableMap().apply { put(monthKey, updatedDayMap) }
        repository.persistAll(updatedAll)

        val targetDate = target.yearMonth.atDay(target.day)
        val updatedBatchPhase = if (target.fromImportBatch && cur.batchPhase is BatchPhase.Result) {
            val updatedSaved = cur.batchPhase.saved.map { item ->
                if (item.targetDate == targetDate) item.copy(record = updatedRec) else item
            }
            cur.batchPhase.copy(saved = updatedSaved)
        } else {
            cur.batchPhase
        }

        prepareAiJob?.cancel()
        smartTouchJob?.cancel()
        sam2Session?.close()
        sam2Session = null

        _uiState.update {
            it.copy(
                recordsByMonth = updatedAll,
                batchPhase = updatedBatchPhase,
                selectedDay = if (target.fromImportBatch) it.selectedDay else target.day,
                justLandedDay = if (target.fromImportBatch) null else target.day,
                canUndo = true,
                editingCutoutTarget = null,
                isApplyingManualErase = false,
                isPreparingAiSession = false,
                aiEditModelProgress = null,
                aiEditError = null,
                aiPreviewMatte = null,
                aiPreviewWidth = 0,
                aiPreviewHeight = 0,
                isRunningAiTouch = false
            ).withReclassifiedImport()
        }
        showCalendarToast(toastMessage)
        if (!target.fromImportBatch) {
            delay(500)
            _uiState.update { it.copy(justLandedDay = null) }
        }
    }

    override fun onCleared() {
        prepareAiJob?.cancel()
        smartTouchJob?.cancel()
        stylizeJob?.cancel()
        sam2Session?.close()
        sam2Session = null
        cutoutStylizer.close()
        super.onCleared()
    }

    // ==========================================
    // IMPORT ACTIONS (Real MediaStore + EXIF + Photo Picker)
    // ==========================================

    fun refreshGalleryCandidates() {
        viewModelScope.launch {
            val scan = scanner.scanRecentPhotos()
            _uiState.update { st ->
                val existingPicked = st.rawCandidates.filter { it.id.startsWith("pick_") }
                val merged = (existingPicked + scan.candidates).distinctBy { it.contentUri }
                st.copy(
                    hasGalleryPermission = scan.hasPermission,
                    rawCandidates = merged
                ).withReclassifiedImport()
            }
        }
    }

    fun addPickedPhotoUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val picked = withContext(Dispatchers.IO) {
                uris.map { uri -> scanner.candidateFromUri(uri, "pick_${uri.hashCode()}") }
            }
            _uiState.update { st ->
                val merged = (picked + st.rawCandidates).distinctBy { it.contentUri }
                st.copy(rawCandidates = merged).withReclassifiedImport()
            }
        }
    }

    fun applyDateRange(presetId: String, start: LocalDate, end: LocalDate) {
        val safeEnd = if (end.isBefore(start)) start else end
        _uiState.update {
            it.copy(
                datePresetId = presetId,
                dateStart = start,
                dateEnd = safeEnd
            ).withReclassifiedImport()
        }
    }

    fun cycleImportWindow() {
        _uiState.update {
            it.copy(windowIdx = (it.windowIdx + 1) % DefaultImportWindows.size).withReclassifiedImport()
        }
    }

    fun toggleCandidateSelection(id: String) {
        _uiState.update { st ->
            val next = st.unselectedCandidateIds.toMutableSet()
            if (next.contains(id)) next.remove(id) else next.add(id)
            st.copy(unselectedCandidateIds = next)
        }
    }

    fun chooseSameDayOption(date: LocalDate, candidateId: String) {
        _uiState.update { st ->
            val next = st.sameDayChoices.toMutableMap().apply { put(date, candidateId) }
            st.copy(sameDayChoices = next).withReclassifiedImport()
        }
    }

    fun clearImportCandidates() {
        _uiState.update {
            it.copy(
                rawCandidates = emptyList(),
                unselectedCandidateIds = emptySet(),
                sameDayChoices = emptyMap(),
                replaceExistingDates = emptySet(),
                undatedAssignments = emptyMap()
            ).withReclassifiedImport()
        }
    }

    fun setConflictReplace(date: LocalDate, replace: Boolean) {
        _uiState.update { st ->
            val next = st.replaceExistingDates.toMutableSet()
            if (replace) next.add(date) else next.remove(date)
            st.copy(replaceExistingDates = next).withReclassifiedImport()
        }
    }

    fun toggleUndatedAssign(candidateId: String) {
        _uiState.update { st ->
            val next = st.undatedAssignments.toMutableMap()
            if (next.containsKey(candidateId)) next.remove(candidateId)
            else next[candidateId] = LocalDate.now()
            st.copy(undatedAssignments = next).withReclassifiedImport()
        }
    }

    fun toggleOutOfWindowExpanded() {
        _uiState.update { it.copy(outOfWindowExpanded = !it.outOfWindowExpanded) }
    }

    fun startBatchImport() {
        val queue = _uiState.value.confirmedImportItems()
        if (queue.isEmpty()) return

        viewModelScope.launch {
            val saved = mutableListOf<BatchSavedItem>()
            val skipped = mutableListOf<String>()
            val completedChips = mutableListOf<String>()

            for ((idx, pair) in queue.withIndex()) {
                val (cand, targetDate) = pair
                _uiState.update {
                    it.copy(batchPhase = BatchPhase.Processing(idx, queue.size, cand, completedChips.toList()))
                }

                val recordOrNull: OutfitRecord? = processCandidateCutoutOrAsk(cand, targetDate, completedChips) { item, date, chips ->
                    _uiState.update { it.copy(batchPhase = BatchPhase.FailureChoice(item, date, chips)) }
                    suspendCancellableCoroutine { cont ->
                        failureContinuation = { saveOriginal -> cont.resume(saveOriginal) }
                    }
                }

                if (recordOrNull != null) {
                    saved.add(BatchSavedItem(cand, targetDate, recordOrNull))
                    completedChips.add("${targetDate.monthValue}.${targetDate.dayOfMonth}")
                } else {
                    skipped.add("${cand.dateLabel} ${cand.timeLabel} · 누끼 실패로 건너뜀")
                }
            }

            val allByMonth = _uiState.value.recordsByMonth.toMutableMap()
            saved.forEach { b ->
                val ymKey = YearMonth.from(b.targetDate).toString()
                val dayMap = allByMonth[ymKey].orEmpty().toMutableMap()
                dayMap[b.targetDate.dayOfMonth] = b.record.copy(day = b.targetDate.dayOfMonth)
                allByMonth[ymKey] = dayMap
            }
            repository.persistAll(allByMonth)

            val st = _uiState.value
            val unresolved = skipped.toMutableList()
            st.classifiedImport.readyItems.forEach { r ->
                if (st.unselectedCandidateIds.contains(r.id)) {
                    unresolved.add("${r.dateLabel} ${r.timeLabel} · 선택 해제됨")
                }
            }
            st.classifiedImport.existingConflicts.forEach { c ->
                if (!c.replaceWithNew) {
                    unresolved.add("${c.dateLabel} · 기존 저장 사진 유지")
                }
            }
            st.classifiedImport.undatedItems.forEach { u ->
                if (u.assignedDate == null) {
                    unresolved.add("촬영일시 없음 · 날짜 미지정")
                }
            }

            val lastSavedYm = saved.lastOrNull()?.let { YearMonth.from(it.targetDate) } ?: st.activeYearMonth
            _uiState.update {
                it.copy(
                    activeYearMonth = lastSavedYm,
                    recordsByMonth = allByMonth,
                    batchPhase = BatchPhase.Result(saved, unresolved)
                ).withReclassifiedImport()
            }
            saved.forEach { b ->
                val ymKey = YearMonth.from(b.targetDate).toString()
                val uri = runCatching { Uri.parse(b.candidate.contentUri) }.getOrNull()
                enrichRecordMetadataAsync(ymKey, b.targetDate.dayOfMonth, uri)
            }
        }
    }

    private suspend fun processCandidateCutoutOrAsk(
        cand: ImportCandidate,
        targetDate: LocalDate,
        completedChips: List<String>,
        askUserOnFailure: suspend (ImportCandidate, LocalDate, List<String>) -> BatchFailureResolution
    ): OutfitRecord? {
        val day = targetDate.dayOfMonth
        val bmp = scanner.loadBitmapFromUri(Uri.parse(cand.contentUri)) ?: return null
        val origPath = repository.saveOriginalBitmap(bmp, "imp_$day")
        val cutoutRes = SubjectCutoutEngine.extractForegroundCutout(
            context = getApplication(),
            source = bmp,
            addStickerBorder = _uiState.value.stickerBorderEnabled,
            mode = _uiState.value.cutoutMode,
            onModelProgress = { prog ->
                _uiState.update {
                    it.copy(
                        cutoutModelProgress = if (prog < 1f) prog else null,
                        isCutoutModelReady = prog >= 1f
                    )
                }
            }
        )
        if (cutoutRes.isFailure) {
            return when (val resolution = askUserOnFailure(cand, targetDate, completedChips)) {
                BatchFailureResolution.Skip -> null
                BatchFailureResolution.SaveOriginal ->
                    OutfitRecord(day, cand.timeLabel, SaveType.ORIGINAL, originalPath = origPath)
                is BatchFailureResolution.ManualCutout -> {
                    val cutoutPath = repository.saveCutoutBitmap(resolution.bitmap, "sam_imp_$day")
                    OutfitRecord(day, cand.timeLabel, SaveType.CUTOUT, cutoutPath = cutoutPath, originalPath = origPath)
                }
            }
        }
        val cutoutPath = repository.saveCutoutBitmap(cutoutRes.getOrThrow(), "imp_$day")
        return OutfitRecord(day, cand.timeLabel, SaveType.CUTOUT, cutoutPath = cutoutPath, originalPath = origPath)
    }

    fun resolveBatchFailure(saveAsOriginal: Boolean) {
        val cont = failureContinuation ?: return
        failureContinuation = null
        cont(if (saveAsOriginal) BatchFailureResolution.SaveOriginal else BatchFailureResolution.Skip)
    }

    fun closeBatchResultAndGoToCalendar() {
        _uiState.update { it.copy(batchPhase = null, activeTab = MainTab.CALENDAR) }
        runwayJob?.cancel()
    }

    // ==========================================
    // RUNWAY ACTIONS
    // ==========================================

    fun setRunwayMode(mode: RunwayMode) {
        _uiState.update { it.copy(runwayMode = mode, runwayLookbookInspectItem = null) }
    }

    fun openCalendarDate(yearMonth: YearMonth, day: Int) {
        val targetYm = clampYearMonth(yearMonth)
        stylizeJob?.cancel()
        _uiState.update {
            it.copy(
                activeTab = MainTab.CALENDAR,
                activeYearMonth = targetYm,
                calendarThemeId = nextCalendarThemeId(it),
                weatherType = seasonForYearMonth(targetYm).defaultWeather,
                selectedDay = day,
                isStageCutoutStylized = false,
                isStylizingStageCutout = false,
                styledStageBitmap = null,
                runwayLookbookInspectItem = null
            )
        }
        runwayJob?.cancel()
        refreshCalendarSelectedDayWeather()
    }

    fun toggleRunwayBeforeAfterMonochrome() {
        _uiState.update { it.copy(runwayBeforeAfterMonochrome = !it.runwayBeforeAfterMonochrome) }
    }

    fun openLookbookCoverModal(item: RunwayLookItem) {
        _uiState.update { it.copy(runwayLookbookInspectItem = item) }
    }

    fun dismissLookbookCoverModal() {
        _uiState.update { it.copy(runwayLookbookInspectItem = null) }
    }

    fun selectRunwayEdition(edition: MagazineEdition) {
        _uiState.update {
            it.copy(
                runwayEdition = edition,
                runwayBackdropId = edition.backdropIds.first(),
                runwayAutoRotateBackdrop = true,
                runwayTransition = edition.defaultTransition,
                runwayBackdropBlurDp = edition.defaultBlurDp
            )
        }
    }

    fun selectRunwayBackdrop(id: String) {
        val matchingEdition = DefaultRunwayBackdrops.find { it.id == id }?.edition
        _uiState.update { cur ->
            cur.copy(
                runwayBackdropId = id,
                runwayEdition = matchingEdition ?: cur.runwayEdition,
                runwayAutoRotateBackdrop = false
            )
        }
    }

    fun toggleRunwayAutoRotateBackdrop() {
        _uiState.update { cur ->
            val next = !cur.runwayAutoRotateBackdrop
            val resetId = if (next && cur.runwayBackdropId == "custom") {
                cur.runwayEdition.backdropIds.first()
            } else cur.runwayBackdropId
            cur.copy(runwayAutoRotateBackdrop = next, runwayBackdropId = resetId)
        }
    }

    fun setRunwayBackdropBlur(dp: Float) {
        _uiState.update { it.copy(runwayBackdropBlurDp = dp.coerceIn(0f, 8f)) }
    }

    fun setRunwayPeriod(period: RunwayPeriod) {
        _uiState.update { it.copy(runwayPeriod = period, runwaySlideIdx = 0) }
    }

    fun setCustomBackdropUri(uri: Uri) {
        _uiState.update {
            it.copy(
                runwayBackdropId = "custom",
                runwayAutoRotateBackdrop = false,
                customBackdropUri = uri.toString()
            )
        }
    }

    fun enrichMissingRunwayMetadata() {
        if (metadataBackfillRunning) return
        val targets = _uiState.value.allChronologicalLooks()
            .filter { it.record.weatherKey == null || it.record.locationLabel == null }
            .takeLast(12)
        if (targets.isEmpty()) return

        metadataBackfillRunning = true
        viewModelScope.launch {
            try {
                for (item in targets) {
                    val ymKey = item.yearMonth.toString()
                    val day = item.record.day
                    val date = runCatching { item.yearMonth.atDay(day) }.getOrNull() ?: continue
                    val info = locationWeatherService.resolveForDate(date, null)
                    if (info.weatherKey != null || info.locationLabel != null) {
                        applyMetadataUpdate(ymKey, day, info)
                    }
                }
            } finally {
                metadataBackfillRunning = false
            }
        }
    }

    private fun enrichRecordMetadataAsync(ymKey: String, day: Int, photoUri: Uri?) {
        val ym = runCatching { YearMonth.parse(ymKey) }.getOrNull() ?: return
        val date = runCatching { ym.atDay(day) }.getOrNull() ?: return
        viewModelScope.launch {
            val info = locationWeatherService.resolveForDate(date, photoUri)
            if (info.weatherKey != null || info.locationLabel != null) {
                applyMetadataUpdate(ymKey, day, info)
            }
        }
    }

    private suspend fun applyMetadataUpdate(
        ymKey: String,
        day: Int,
        info: com.entryway.runway.media.LocationWeatherInfo
    ) {
        var persistedMap: Map<String, Map<Int, OutfitRecord>>? = null
        _uiState.update { cur ->
            val monthMap = cur.recordsByMonth[ymKey] ?: return@update cur
            val existing = monthMap[day] ?: return@update cur
            val updated = existing.copy(
                locationLabel = existing.locationLabel ?: info.locationLabel,
                weatherKey = existing.weatherKey ?: info.weatherKey,
                weatherLabel = existing.weatherLabel ?: info.weatherLabel,
                tempC = existing.tempC ?: info.tempC
            )
            val newMonthMap = monthMap.toMutableMap().apply { put(day, updated) }
            val newAll = cur.recordsByMonth.toMutableMap().apply { put(ymKey, newMonthMap) }
            val refreshedInspect = cur.runwayLookbookInspectItem?.let { insp ->
                if (insp.yearMonth.toString() == ymKey && insp.record.day == day) {
                    insp.copy(record = updated)
                } else insp
            }
            persistedMap = newAll
            cur.copy(recordsByMonth = newAll, runwayLookbookInspectItem = refreshedInspect)
        }
        persistedMap?.let { repository.persistAll(it) }
    }

    fun saveRunwayStagePoster(overrideItem: RunwayLookItem? = null) {
        val st = _uiState.value
        val showItems = st.runwayShowItems()
        val hasGrowth = st.runwayMode == RunwayMode.GROWTH && st.growthLineup().isNotEmpty()
        if (overrideItem == null && showItems.isEmpty() && !hasGrowth) return
        viewModelScope.launch {
            val poster = RunwayPosterRenderer.render(getApplication(), scanner, st, overrideItem)
            val uri = repository.saveBitmapToGallery(poster, "Runway_${st.runwayEdition.id}_${System.currentTimeMillis()}")
            val msg = if (uri != null) "런웨이 화보 카드를 앨범(Pictures/EntrywayRunway)에 저장했어요" else "앨범 저장에 실패했어요"
            _uiState.update { it.copy(runwayToast = msg) }
            delay(2800)
            _uiState.update { it.copy(runwayToast = null) }
        }
    }

    fun exportAndShareMonthlyPoster(onReadyToShare: (Uri) -> Unit) {
        val st = _uiState.value
        val season = st.currentSeason
        val theme = st.currentCalendarTheme
        val records = st.currentRecords
        viewModelScope.launch {
            showCalendarToast("이달의 엽서를 만들고 있어요...")
            val uri = withContext(Dispatchers.IO) {
                val poster = MonthlyPosterExporter.renderMonthlyPosterBitmap(
                    context = getApplication(),
                    season = season,
                    theme = theme,
                    records = records,
                    selectedDay = st.selectedDay,
                    stickerBorderEnabled = st.stickerBorderEnabled
                )
                try {
                    repository.saveBitmapToGallery(
                        poster,
                        "EntrywayRunway_${st.currentMonthKey}_poster_${System.currentTimeMillis()}"
                    )
                } finally {
                    if (!poster.isRecycled) poster.recycle()
                }
            }
            if (uri != null) {
                showCalendarToast("앨범에 저장했어요 · 바로 공유할 수 있어요")
                onReadyToShare(uri)
            } else {
                showCalendarToast("월간 엽서 저장에 실패했어요")
            }
        }
    }

    fun exportStageSnapshot(bitmap: Bitmap, onReadyToShare: (Uri) -> Unit) {
        val st = _uiState.value
        viewModelScope.launch {
            showCalendarToast("현재 화면을 저장하고 있어요...")
            val uri = withContext(Dispatchers.IO) {
                try {
                    repository.saveBitmapToGallery(
                        bitmap,
                        "EntrywayRunway_${st.currentMonthKey}_stage_${System.currentTimeMillis()}"
                    )
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }
            if (uri != null) {
                showCalendarToast("현재 화면을 앨범(Pictures/EntrywayRunway)에 저장했어요")
                onReadyToShare(uri)
            } else {
                showCalendarToast("화면 내보내기에 실패했어요")
            }
        }
    }

    // ==========================================
    // IN-APP UPDATER
    // ==========================================

    fun setCalendarBgMode(mode: CalendarBgMode) {
        prefs.edit().putString("calendar_bg_mode", mode.name).apply()
        _uiState.update { st ->
            val nextId = if (mode == CalendarBgMode.RANDOM) pickRandomThemeId(st.calendarThemeId) else st.calendarThemeId
            if (mode == CalendarBgMode.PINNED) {
                prefs.edit().putString("calendar_pinned_theme_id", nextId).apply()
            }
            st.copy(calendarBgMode = mode, calendarThemeId = nextId)
        }
    }

    fun selectCalendarTheme(themeId: String) {
        val resolved = findCalendarTheme(themeId).id
        prefs.edit()
            .putString("calendar_bg_mode", CalendarBgMode.PINNED.name)
            .putString("calendar_pinned_theme_id", resolved)
            .apply()
        stylizeJob?.cancel()
        _uiState.update {
            it.copy(
                calendarBgMode = CalendarBgMode.PINNED,
                calendarThemeId = resolved,
                isStageCutoutStylized = false,
                isStylizingStageCutout = false,
                styledStageBitmap = null
            )
        }
    }

    fun setCutoutMode(mode: CutoutMode) {
        val ready = SubjectCutoutEngine.isModelDownloadedForMode(getApplication(), mode)
        _uiState.update {
            it.copy(
                cutoutMode = mode,
                isCutoutModelReady = ready,
                cutoutModelError = null
            )
        }
    }

    fun toggleStickerBorder() {
        _uiState.update { it.copy(stickerBorderEnabled = !it.stickerBorderEnabled) }
    }

    fun toggleRunwayShutterSound() {
        _uiState.update { it.copy(runwayShutterSoundEnabled = !it.runwayShutterSoundEnabled) }
    }

    fun preDownloadCutoutModel() {
        val st = _uiState.value
        if (st.cutoutModelProgress != null) return
        if (SubjectCutoutEngine.isModelDownloadedForMode(getApplication(), st.cutoutMode)) {
            _uiState.update { it.copy(isCutoutModelReady = true, cutoutModelProgress = null, cutoutModelError = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(cutoutModelProgress = 0f, cutoutModelError = null) }
            runCatching {
                val progressCb: (Float) -> Unit = { prog ->
                    _uiState.update {
                        it.copy(
                            cutoutModelProgress = if (prog < 1f) prog else null,
                            isCutoutModelReady = prog >= 1f
                        )
                    }
                }
                if (st.cutoutMode == CutoutMode.ULTRA) {
                    SubjectCutoutEngine.ensureBiRefNetDownloaded(getApplication(), progressCb)
                } else {
                    SubjectCutoutEngine.ensureModelDownloaded(getApplication(), progressCb)
                }
            }.onSuccess {
                _uiState.update { it.copy(isCutoutModelReady = true, cutoutModelProgress = null, cutoutModelError = null) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        cutoutModelProgress = null,
                        cutoutModelError = err.message ?: "누끼 엔진 다운로드에 실패했어요."
                    )
                }
            }
        }
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(updateState = UpdateUiState.Checking) }
            }
            val res = AppUpdater.checkLatestRelease(_uiState.value.currentAppVersion)
            res.onSuccess { release ->
                if (release != null) {
                    lastAvailableRelease = release
                    _uiState.update { it.copy(updateState = UpdateUiState.Available(release)) }
                } else if (!silent) {
                    _uiState.update { it.copy(updateState = UpdateUiState.UpToDate) }
                }
            }.onFailure { err ->
                if (!silent) {
                    _uiState.update {
                        it.copy(updateState = UpdateUiState.Error(err.message ?: "업데이트 확인 중 오류가 발생했어요"))
                    }
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val st = _uiState.value
        val release = when (val u = st.updateState) {
            is UpdateUiState.Available -> u.release
            is UpdateUiState.Error -> lastAvailableRelease ?: run {
                checkForAppUpdate(silent = false)
                return
            }
            is UpdateUiState.ReadyToInstall -> {
                AppUpdater.launchApkInstaller(getApplication(), u.apkFile)
                return
            }
            else -> return
        }
        lastAvailableRelease = release
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateState = UpdateUiState.Downloading(
                        release,
                        DownloadProgressSnapshot(totalBytes = release.sizeBytes)
                    )
                )
            }
            val dlRes = AppUpdater.downloadApk(getApplication(), release.apkDownloadUrl) { snap ->
                _uiState.update { cur ->
                    if (cur.updateState is UpdateUiState.Downloading) {
                        cur.copy(updateState = UpdateUiState.Downloading(release, snap))
                    } else cur
                }
            }
            dlRes.onSuccess { apkFile ->
                _uiState.update { it.copy(updateState = UpdateUiState.ReadyToInstall(release, apkFile)) }
                AppUpdater.launchApkInstaller(getApplication(), apkFile)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(updateState = UpdateUiState.Error(err.message ?: "APK 다운로드에 실패했어요"))
                }
            }
        }
    }

    fun cancelAppUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        val cur = _uiState.value.updateState
        if (cur is UpdateUiState.Downloading) {
            _uiState.update { it.copy(updateState = UpdateUiState.Available(cur.release)) }
        }
    }

    private fun syncRunwayAutoplay() {
        runwayJob?.cancel()
    }

    private fun MainUiState.withReclassifiedImport(): MainUiState {
        val existingByMonth = recordsByMonth.mapValues { it.value.keys }
        val classified = ImportClassifier.classifySelected(
            candidates = rawCandidates,
            existingRecordedByMonth = existingByMonth,
            sameDayChosenIds = sameDayChoices,
            replaceExistingDates = replaceExistingDates,
            undatedAssignedDates = undatedAssignments
        )
        return copy(classifiedImport = classified)
    }
}
