package com.entryway.runway

import com.entryway.runway.data.ImportCandidate
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.RunwayPeriod
import com.entryway.runway.data.SaveType
import com.entryway.runway.domain.ClassifiedImportResult
import com.entryway.runway.domain.ExistingDateConflict
import com.entryway.runway.domain.UndatedItem
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.clampYearMonth
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MainUiStateTest {

    private fun sampleRec(day: Int) = OutfitRecord(
        day = day,
        timeLabel = "08:30",
        saveType = SaveType.CUTOUT,
        cutoutPath = "/tmp/$day.png"
    )

    private fun sampleCandidate(id: String, date: LocalDate?) = ImportCandidate(
        id = id,
        date = date,
        minutesOfDay = 8 * 60 + 30,
        timeLabel = "08:30",
        dateLabel = date?.toString() ?: "날짜 미상",
        metaLabel = "08:30",
        contentUri = "content://media/$id"
    )

    @Test
    fun clampYearMonth_respectsMinMaxBounds() {
        assertEquals(YearMonth.of(2026, 1), clampYearMonth(YearMonth.of(2025, 11)))
        assertEquals(YearMonth.of(2030, 12), clampYearMonth(YearMonth.of(2031, 4)))
        assertEquals(YearMonth.of(2027, 6), clampYearMonth(YearMonth.of(2027, 6)))
    }

    @Test
    fun allChronologicalLooks_sortsMonthsAndDaysAscending() {
        val state = MainUiState(
            recordsByMonth = mapOf(
                "2026-12" to mapOf(10 to sampleRec(10), 2 to sampleRec(2)),
                "2026-11" to mapOf(25 to sampleRec(25))
            )
        )
        val looks = state.allChronologicalLooks()
        assertEquals(listOf(25, 2, 10), looks.map { it.record.day })
        assertEquals(YearMonth.of(2026, 11), looks[0].yearMonth)
    }

    @Test
    fun runwayShowItems_filtersWeekMonthAllCorrectly() {
        val decDays = (1..10).associateWith { sampleRec(it) }
        val novDays = mapOf(28 to sampleRec(28))
        val records = mapOf("2026-11" to novDays, "2026-12" to decDays)

        val monthOnly = MainUiState(activeYearMonth = YearMonth.of(2026, 12), recordsByMonth = records, runwayPeriod = RunwayPeriod.MONTH)
        assertEquals(10, monthOnly.runwayShowItems().size)

        val weekOnly = monthOnly.copy(runwayPeriod = RunwayPeriod.WEEK)
        assertEquals(listOf(4, 5, 6, 7, 8, 9, 10), weekOnly.runwayShowItems().map { it.record.day })

        val allLooks = monthOnly.copy(runwayPeriod = RunwayPeriod.ALL)
        assertEquals(11, allLooks.runwayShowItems().size)
    }

    @Test
    fun growthLineup_prefersMultiYearMatchOtherwiseLatest5InMonth() {
        val singleYear = MainUiState(
            activeYearMonth = YearMonth.of(2026, 12),
            recordsByMonth = mapOf("2026-12" to (1..7).associateWith { sampleRec(it) })
        )
        assertEquals(listOf("3일", "4일", "5일", "6일", "7일"), singleYear.growthLineup().map { it.first })

        val multiYear = MainUiState(
            activeYearMonth = YearMonth.of(2027, 12),
            selectedDay = 5,
            recordsByMonth = mapOf(
                "2026-12" to mapOf(5 to sampleRec(5)),
                "2027-12" to mapOf(5 to sampleRec(5))
            )
        )
        assertEquals(listOf("26", "27"), multiYear.growthLineup().map { it.first })
    }

    @Test
    fun confirmedImportItems_respectsSelectionsConflictsAndAssignedUndated() {
        val d1 = LocalDate.of(2026, 12, 1)
        val d2 = LocalDate.of(2026, 12, 2)
        val d3 = LocalDate.of(2026, 12, 3)
        val d4 = LocalDate.of(2026, 12, 4)
        val d5 = LocalDate.of(2026, 12, 5)

        val cReady = sampleCandidate("ready_keep", d1)
        val cSkipped = sampleCandidate("ready_skip", d2)
        val cReplace = sampleCandidate("conflict_replace", d3)
        val cSkipConflict = sampleCandidate("conflict_keep_old", d4)
        val cUndatedAssigned = sampleCandidate("undated_yes", null)
        val cUndatedEmpty = sampleCandidate("undated_no", null)

        val state = MainUiState(
            unselectedCandidateIds = setOf("ready_skip"),
            classifiedImport = ClassifiedImportResult(
                readyItems = listOf(cReady, cSkipped),
                sameDayGroups = emptyList(),
                existingConflicts = listOf(
                    ExistingDateConflict(d3, 3, "12.03", cReplace, replaceWithNew = true),
                    ExistingDateConflict(d4, 4, "12.04", cSkipConflict, replaceWithNew = false)
                ),
                undatedItems = listOf(
                    UndatedItem(cUndatedAssigned, assignedDate = d5),
                    UndatedItem(cUndatedEmpty, assignedDate = null)
                ),
                outOfWindowItems = emptyList()
            )
        )

        val confirmed = state.confirmedImportItems()
        assertEquals(listOf("ready_keep" to d1, "conflict_replace" to d3, "undated_yes" to d5), confirmed.map { it.first.id to it.second })
    }
}
