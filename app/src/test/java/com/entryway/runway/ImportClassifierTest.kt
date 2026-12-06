package com.entryway.runway

import com.entryway.runway.data.ImportCandidate
import com.entryway.runway.domain.ImportClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ImportClassifierTest {

    private fun cand(id: String, date: LocalDate?, mins: Int?, label: String = "08:15") = ImportCandidate(
        id = id,
        date = date,
        minutesOfDay = mins,
        timeLabel = label,
        dateLabel = date?.let { "${it.monthValue}.${it.dayOfMonth}" } ?: "촬영일시 없음",
        metaLabel = "",
        contentUri = "content://media/external/images/media/$id"
    )

    @Test
    fun timeWindow_usesHalfOpenInterval_excludes0759And1100() {
        val startMin = 8 * 60
        val endMin = 11 * 60
        assertFalse(ImportClassifier.isInTimeWindow(7 * 60 + 59, startMin, endMin))
        assertTrue(ImportClassifier.isInTimeWindow(8 * 60, startMin, endMin))
        assertTrue(ImportClassifier.isInTimeWindow(10 * 60 + 59, startMin, endMin))
        assertFalse(ImportClassifier.isInTimeWindow(11 * 60, startMin, endMin))
    }

    @Test
    fun classify_filtersByDateRangeAndSeparatesConflictsAndUndated() {
        val items = listOf(
            cand("nov", LocalDate.of(2026, 11, 28), 8 * 60 + 15),
            cand("dec5_in", LocalDate.of(2026, 12, 5), 8 * 60 + 15),
            cand("dec3_a", LocalDate.of(2026, 12, 3), 8 * 60 + 20, "08:20"),
            cand("dec3_b", LocalDate.of(2026, 12, 3), 9 * 60 + 5, "09:05"),
            cand("dec4_exist", LocalDate.of(2026, 12, 4), 8 * 60 + 30),
            cand("edge_1100", LocalDate.of(2026, 12, 5), 11 * 60, "11:00"),
            cand("edge_0759", LocalDate.of(2026, 12, 6), 7 * 60 + 59, "07:59"),
            cand("undated", null, null)
        )

        val recent7 = ImportClassifier.classify(
            candidates = items,
            startDate = LocalDate.of(2026, 12, 1),
            endDate = LocalDate.of(2026, 12, 7),
            startMin = 8 * 60,
            endMin = 11 * 60,
            existingRecordedDays = setOf(4)
        )

        assertEquals(2, recent7.readyItems.size) // dec5_in + dec3_a (default)
        assertEquals(1, recent7.sameDayGroups.size)
        assertEquals("dec3_a", recent7.sameDayGroups.first().chosenId)
        assertEquals(1, recent7.existingConflicts.size)
        assertFalse(recent7.existingConflicts.first().replaceWithNew)
        assertEquals(1, recent7.undatedItems.size)
        assertEquals(2, recent7.outOfWindowItems.size)

        val recent14 = ImportClassifier.classify(
            candidates = items,
            startDate = LocalDate.of(2026, 11, 24),
            endDate = LocalDate.of(2026, 12, 7),
            startMin = 8 * 60,
            endMin = 11 * 60,
            existingRecordedDays = setOf(4)
        )
        assertEquals(3, recent14.readyItems.size) // nov + dec5_in + dec3_a
    }

    @Test
    fun classifySelected_keepsAllDatesAndTimesWithoutFilteringAndDetectsCrossMonthConflicts() {
        val items = listOf(
            cand("nov_early", LocalDate.of(2026, 11, 28), 6 * 60 + 10, "06:10"),
            cand("dec3_night", LocalDate.of(2026, 12, 3), 22 * 60 + 45, "22:45"),
            cand("dec3_dup", LocalDate.of(2026, 12, 3), 8 * 60 + 20, "08:20"),
            cand("dec4_conflict", LocalDate.of(2026, 12, 4), 14 * 60 + 0, "14:00"),
            cand("undated", null, null)
        )

        val result = ImportClassifier.classifySelected(
            candidates = items,
            existingRecordedByMonth = mapOf(
                "2026-11" to setOf(28),
                "2026-12" to setOf(4)
            ),
            sameDayChosenIds = mapOf(LocalDate.of(2026, 12, 3) to "dec3_dup"),
            replaceExistingDates = setOf(LocalDate.of(2026, 11, 28))
        )

        assertTrue(result.outOfWindowItems.isEmpty())
        assertEquals(1, result.readyItems.size)
        assertEquals("dec3_dup", result.readyItems.first().id)
        assertEquals(1, result.sameDayGroups.size)
        assertEquals(2, result.existingConflicts.size)
        assertTrue(result.existingConflicts.first { it.date == LocalDate.of(2026, 11, 28) }.replaceWithNew)
        assertFalse(result.existingConflicts.first { it.date == LocalDate.of(2026, 12, 4) }.replaceWithNew)
        assertEquals(1, result.undatedItems.size)
    }
}
