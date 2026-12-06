package com.entryway.runway.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.entryway.runway.data.BackdropVisual
import com.entryway.runway.data.DefaultImportWindows
import com.entryway.runway.data.DefaultRunwayBackdrops
import com.entryway.runway.data.DefaultSeasons
import com.entryway.runway.data.ImportCandidate
import com.entryway.runway.data.ImportDatePreset
import com.entryway.runway.data.ImportWindow
import com.entryway.runway.data.MainTab
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.OutfitRepository
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.data.SaveType
import com.entryway.runway.data.SeasonId
import com.entryway.runway.data.SeasonPreset
import com.entryway.runway.data.StageViewMode
import com.entryway.runway.data.WeatherType
import com.entryway.runway.domain.ClassifiedImportResult
import com.entryway.runway.domain.ImportClassifier
import com.entryway.runway.media.GalleryScanner
import com.entryway.runway.media.SubjectCutoutEngine
import com.entryway.runway.ui.components.resolveDrawableId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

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

data class MainUiState(
    val activeTab: MainTab = MainTab.CALENDAR,
    val seasonIdx: Int = 3,
    val weatherType: WeatherType = WeatherType.SNOW,
    val stageMode: StageViewMode = StageViewMode.SINGLE,
    val selectedDay: Int = 6,
    val recordsBySeason: Map<SeasonId, Map<Int, OutfitRecord>> = emptyMap(),
    val justLandedDay: Int? = null,
    val pendingDeleteDay: Int? = null,
    val calendarToast: String? = null,
    val canUndo: Boolean = false,
    // Camera
    val ghostOn: Boolean = true,
    val guidesOn: Boolean = true,
    val ghostAlpha: Float = 0.24f,
    val timerOn: Boolean = false,
    val pendingCapture: Bitmap? = null,
    val isCapturingCutout: Boolean = false,
    val captureCutoutError: String? = null,
    // Import
    val isSampleImportDemo: Boolean = true,
    val datePresets: List<ImportDatePreset> = emptyList(),
    val datePresetId: String = "7d",
    val dateStart: LocalDate = LocalDate.of(2026, 12, 1),
    val dateEnd: LocalDate = LocalDate.of(2026, 12, 7),
    val windowIdx: Int = 0,
    val rawCandidates: List<ImportCandidate> = emptyList(),
    val unselectedCandidateIds: Set<String> = emptySet(),
    val sameDayChoices: Map<LocalDate, String> = emptyMap(),
    val replaceExistingDays: Set<Int> = emptySet(),
    val undatedAssignments: Map<String, LocalDate> = emptyMap(),
    val outOfWindowExpanded: Boolean = false,
    val classifiedImport: ClassifiedImportResult = ClassifiedImportResult(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
    val batchPhase: BatchPhase? = null,
    // Runway
    val runwayMode: RunwayMode = RunwayMode.WEEK,
    val runwayBackdropId: String = "winter",
    val customBackdropUri: String? = null,
    val runwaySlideIdx: Int = 0,
    val runwayPlaying: Boolean = true,
    val runwayToast: String? = null
) {
    val currentSeason: SeasonPreset get() = DefaultSeasons[seasonIdx]
    val currentRecords: Map<Int, OutfitRecord> get() = recordsBySeason[currentSeason.id].orEmpty()
    val currentWindow: ImportWindow get() = DefaultImportWindows[windowIdx]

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

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = OutfitRepository(application)
    private val scanner = GalleryScanner(application)

    private val baseToday = LocalDate.of(2026, 12, 7)
    private val defaultPresets = listOf(
        ImportDatePreset("7d", "최근 7일", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7), "12.01–12.07"),
        ImportDatePreset("14d", "최근 14일", LocalDate.of(2026, 11, 24), LocalDate.of(2026, 12, 7), "11.24–12.07"),
        ImportDatePreset("month", "이번 달 (12월)", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), "12.01–12.31"),
        ImportDatePreset("30d", "최근 30일", LocalDate.of(2026, 11, 8), LocalDate.of(2026, 12, 7), "11.08–12.07"),
    )

    private val _uiState = MutableStateFlow(MainUiState(datePresets = defaultPresets))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var undoRecordsSnapshot: Map<SeasonId, Map<Int, OutfitRecord>>? = null
    private var undoSelectedDay: Int = 6
    private var toastJob: Job? = null
    private var runwayJob: Job? = null
    private var failureContinuation: ((Boolean) -> Unit)? = null

    init {
        viewModelScope.launch {
            val loaded = repository.loadRecordsBySeason()
            _uiState.update { s ->
                s.copy(recordsBySeason = loaded).withReclassifiedImport()
            }
            refreshGalleryCandidates()
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == MainTab.RUNWAY) {
            syncRunwayAutoplay()
        } else {
            runwayJob?.cancel()
        }
    }

    // ==========================================
    // CALENDAR ACTIONS
    // ==========================================

    fun stepSeason(delta: Int) {
        _uiState.update { st ->
            val nextIdx = (st.seasonIdx + delta + DefaultSeasons.size) % DefaultSeasons.size
            val nextSeason = DefaultSeasons[nextIdx]
            st.copy(
                seasonIdx = nextIdx,
                weatherType = nextSeason.defaultWeather,
                selectedDay = 6
            ).withReclassifiedImport()
        }
    }

    fun cycleWeather() {
        val list = WeatherType.entries
        _uiState.update { st ->
            val next = list[(list.indexOf(st.weatherType) + 1) % list.size]
            st.copy(weatherType = next)
        }
    }

    fun setStageMode(mode: StageViewMode) {
        _uiState.update { it.copy(stageMode = mode) }
    }

    fun selectDay(day: Int) {
        _uiState.update { it.copy(selectedDay = day) }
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
        val season = st.currentSeason
        val currentMap = st.currentRecords
        if (!currentMap.containsKey(day)) return

        undoRecordsSnapshot = st.recordsBySeason
        undoSelectedDay = st.selectedDay

        val updatedDayMap = currentMap.toMutableMap().apply { remove(day) }
        val nextSelected = if (st.selectedDay == day) {
            updatedDayMap.keys.maxOrNull() ?: 1
        } else st.selectedDay

        val updatedAll = st.recordsBySeason.toMutableMap().apply {
            put(season.id, updatedDayMap)
        }
        _uiState.update {
            it.copy(
                recordsBySeason = updatedAll,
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
        val season = st.currentSeason
        val currentMap = st.currentRecords
        val srcRecord = currentMap[sourceDay] ?: return
        if (targetDay !in 1..season.daysInMonth) return

        undoRecordsSnapshot = st.recordsBySeason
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

        val updatedAll = st.recordsBySeason.toMutableMap().apply {
            put(season.id, updatedDayMap)
        }
        _uiState.update {
            it.copy(
                recordsBySeason = updatedAll,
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
                recordsBySeason = snap,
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
        val bmp = _uiState.value.pendingCapture ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isCapturingCutout = true, captureCutoutError = null) }
            val origPath = repository.saveOriginalBitmap(bmp, "cam")
            val targetDay = 7
            val nowTime = "%02d:%02d".format(java.time.LocalTime.now().hour, java.time.LocalTime.now().minute)

            val newRecord: OutfitRecord = if (forceOriginal) {
                OutfitRecord(targetDay, nowTime, SaveType.ORIGINAL, originalPath = origPath)
            } else {
                val cutoutRes = SubjectCutoutEngine.extractForegroundCutout(bmp)
                if (cutoutRes.isFailure) {
                    _uiState.update {
                        it.copy(
                            isCapturingCutout = false,
                            captureCutoutError = "기기 내 누끼 분리에 실패했어요. 원본으로 저장할까요?"
                        )
                    }
                    return@launch
                }
                val cutoutPath = repository.saveCutoutBitmap(cutoutRes.getOrThrow(), "cam")
                OutfitRecord(targetDay, nowTime, SaveType.CUTOUT, cutoutPath = cutoutPath, originalPath = origPath)
            }

            val st = _uiState.value
            val seasonId = st.currentSeason.id
            val updatedDayMap = st.currentRecords.toMutableMap().apply { put(targetDay, newRecord) }
            val updatedAll = st.recordsBySeason.toMutableMap().apply { put(seasonId, updatedDayMap) }
            repository.persistAll(updatedAll)

            _uiState.update {
                it.copy(
                    recordsBySeason = updatedAll,
                    selectedDay = targetDay,
                    justLandedDay = targetDay,
                    pendingCapture = null,
                    isCapturingCutout = false,
                    captureCutoutError = null,
                    activeTab = MainTab.CALENDAR
                ).withReclassifiedImport()
            }
            delay(500)
            _uiState.update { it.copy(justLandedDay = null) }
        }
    }

    // ==========================================
    // IMPORT ACTIONS (Date Range + Window + ML Kit)
    // ==========================================

    fun refreshGalleryCandidates() {
        viewModelScope.launch {
            val scan = scanner.scanRecentPhotos()
            _uiState.update { st ->
                st.copy(
                    isSampleImportDemo = scan.isUsingSampleDemo,
                    rawCandidates = scan.candidates
                ).withReclassifiedImport()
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

    fun setConflictReplace(dayOfMonth: Int, replace: Boolean) {
        _uiState.update { st ->
            val next = st.replaceExistingDays.toMutableSet()
            if (replace) next.add(dayOfMonth) else next.remove(dayOfMonth)
            st.copy(replaceExistingDays = next).withReclassifiedImport()
        }
    }

    fun toggleUndatedAssign(candidateId: String) {
        _uiState.update { st ->
            val next = st.undatedAssignments.toMutableMap()
            if (next.containsKey(candidateId)) next.remove(candidateId)
            else next[candidateId] = LocalDate.of(2026, 12, 11)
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
                delay(240)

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

            // Persist all saved records into repository
            val allBySeason = _uiState.value.recordsBySeason.toMutableMap()
            val curSeason = _uiState.value.currentSeason
            val dayMap = allBySeason[curSeason.id].orEmpty().toMutableMap()
            saved.forEach { b ->
                dayMap[b.targetDate.dayOfMonth] = b.record.copy(day = b.targetDate.dayOfMonth)
            }
            allBySeason[curSeason.id] = dayMap
            repository.persistAll(allBySeason)

            // Collect unresolved lines honestly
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

            _uiState.update {
                it.copy(
                    recordsBySeason = allBySeason,
                    batchPhase = BatchPhase.Result(saved, unresolved)
                ).withReclassifiedImport()
            }
        }
    }

    private suspend fun processCandidateCutoutOrAsk(
        cand: ImportCandidate,
        targetDate: LocalDate,
        completedChips: List<String>,
        askUserOnFailure: suspend (ImportCandidate, LocalDate, List<String>) -> Boolean
    ): OutfitRecord? {
        val day = targetDate.dayOfMonth
        if (cand.simulateCutoutFail) {
            val saveOriginal = askUserOnFailure(cand, targetDate, completedChips)
            return if (saveOriginal) {
                OutfitRecord(day, cand.timeLabel, SaveType.ORIGINAL, drawableName = cand.sampleDrawableName)
            } else null
        }

        if (cand.contentUri != null) {
            val bmp = scanner.loadBitmapFromUri(Uri.parse(cand.contentUri))
            if (bmp == null) {
                return null
            }
            val origPath = repository.saveOriginalBitmap(bmp, "imp_$day")
            val cutoutRes = SubjectCutoutEngine.extractForegroundCutout(bmp)
            if (cutoutRes.isFailure) {
                val saveOriginal = askUserOnFailure(cand, targetDate, completedChips)
                return if (saveOriginal) {
                    OutfitRecord(day, cand.timeLabel, SaveType.ORIGINAL, originalPath = origPath)
                } else null
            }
            val cutoutPath = repository.saveCutoutBitmap(cutoutRes.getOrThrow(), "imp_$day")
            return OutfitRecord(day, cand.timeLabel, SaveType.CUTOUT, cutoutPath = cutoutPath, originalPath = origPath)
        }

        // Bundled sample demonstration record
        return OutfitRecord(day, cand.timeLabel, SaveType.CUTOUT, drawableName = cand.sampleDrawableName)
    }

    fun resolveBatchFailure(saveAsOriginal: Boolean) {
        val cont = failureContinuation ?: return
        failureContinuation = null
        cont(saveAsOriginal)
    }

    fun closeBatchResultAndGoToCalendar() {
        _uiState.update { it.copy(batchPhase = null, activeTab = MainTab.CALENDAR) }
        runwayJob?.cancel()
    }

    // ==========================================
    // RUNWAY ACTIONS
    // ==========================================

    fun setRunwayMode(mode: RunwayMode) {
        _uiState.update { it.copy(runwayMode = mode) }
        syncRunwayAutoplay()
    }

    fun selectRunwayBackdrop(id: String) {
        _uiState.update { it.copy(runwayBackdropId = id) }
    }

    fun setCustomBackdropUri(uri: Uri) {
        _uiState.update {
            it.copy(
                runwayBackdropId = "custom",
                customBackdropUri = uri.toString()
            )
        }
    }

    fun toggleRunwayPlay() {
        _uiState.update { it.copy(runwayPlaying = !it.runwayPlaying) }
        syncRunwayAutoplay()
    }

    fun saveRunwayStagePoster() {
        viewModelScope.launch {
            val st = _uiState.value
            val poster = renderRunwayPosterBitmap(st)
            val uri = repository.saveBitmapToGallery(poster, "Runway_${System.currentTimeMillis()}")
            val msg = if (uri != null) "런웨이 카드를 앨범(Pictures/EntrywayRunway)에 저장했어요" else "앨범 저장에 실패했어요"
            _uiState.update { it.copy(runwayToast = msg) }
            delay(2800)
            _uiState.update { it.copy(runwayToast = null) }
        }
    }

    private suspend fun renderRunwayPosterBitmap(st: MainUiState): Bitmap = withContext(Dispatchers.Default) {
        val w = 1080
        val h = 1440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val ctx = getApplication<Application>()

        val bd = DefaultRunwayBackdrops.find { it.id == st.runwayBackdropId } ?: DefaultRunwayBackdrops.first()
        when (val vis = bd.visual) {
            is BackdropVisual.DrawableBg -> {
                val resId = resolveDrawableId(ctx, vis.drawableName)
                if (resId != 0) {
                    val bgBmp = BitmapFactory.decodeResource(ctx.resources, resId)
                    canvas.drawBitmap(bgBmp, null, android.graphics.Rect(0, 0, w, h), null)
                }
            }
            is BackdropVisual.CustomPhoto -> {
                val uriStr = st.customBackdropUri
                val bgBmp = if (!uriStr.isNullOrBlank()) scanner.loadBitmapFromUri(Uri.parse(uriStr), 1440) else null
                if (bgBmp != null) {
                    canvas.drawBitmap(bgBmp, null, android.graphics.Rect(0, 0, w, h), null)
                } else {
                    canvas.drawColor(0xFFF6F4EF.toInt())
                }
            }
            is BackdropVisual.StudioBg -> {
                val paint = Paint().apply {
                    shader = LinearGradient(0f, 0f, 0f, h * 0.76f, vis.topHex.toInt(), vis.wallHex.toInt(), Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h * 0.76f, paint)
                val floorPaint = Paint().apply { color = vis.floorHex.toInt() }
                canvas.drawRect(0f, h * 0.76f, w.toFloat(), h.toFloat(), floorPaint)
            }
        }

        val sortedRecords = st.currentRecords.values.sortedBy { it.day }
        val activeRec = if (sortedRecords.isNotEmpty()) sortedRecords[st.runwaySlideIdx % sortedRecords.size] else OutfitRecord(6, "08:15", SaveType.CUTOUT, "sample_outfit_1")
        val actorBmp: Bitmap? = when {
            !activeRec.cutoutPath.isNullOrBlank() && File(activeRec.cutoutPath).exists() -> BitmapFactory.decodeFile(activeRec.cutoutPath)
            !activeRec.drawableName.isNullOrBlank() -> {
                val id = resolveDrawableId(ctx, activeRec.drawableName)
                if (id != 0) BitmapFactory.decodeResource(ctx.resources, id) else null
            }
            else -> null
        }
        if (actorBmp != null) {
            val targetH = h * 0.68f
            val scale = targetH / actorBmp.height.coerceAtLeast(1)
            val targetW = actorBmp.width * scale
            val left = (w - targetW) / 2f
            val top = h * 0.88f - targetH
            canvas.drawBitmap(actorBmp, null, android.graphics.RectF(left, top, left + targetW, top + targetH), null)
        }
        bmp
    }

    private fun syncRunwayAutoplay() {
        runwayJob?.cancel()
        val st = _uiState.value
        if (st.activeTab == MainTab.RUNWAY && st.runwayMode == RunwayMode.WEEK && st.runwayPlaying) {
            runwayJob = viewModelScope.launch {
                while (true) {
                    delay(1500)
                    _uiState.update { cur ->
                        val count = cur.currentRecords.size.coerceAtLeast(1)
                        cur.copy(runwaySlideIdx = (cur.runwaySlideIdx + 1) % count)
                    }
                }
            }
        }
    }

    private fun MainUiState.withReclassifiedImport(): MainUiState {
        val win = DefaultImportWindows[windowIdx]
        val existingDays = recordsBySeason[DefaultSeasons[seasonIdx].id].orEmpty().keys
        val classified = ImportClassifier.classify(
            candidates = rawCandidates,
            startDate = dateStart,
            endDate = dateEnd,
            startMin = win.startMin,
            endMin = win.endMin,
            existingRecordedDays = existingDays,
            sameDayChosenIds = sameDayChoices,
            replaceExistingDays = replaceExistingDays,
            undatedAssignedDates = undatedAssignments,
            targetMonth = DefaultSeasons[seasonIdx].monthNum
        )
        return copy(classifiedImport = classified)
    }
}
