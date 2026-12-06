package com.entryway.runway.domain

import com.entryway.runway.data.ImportCandidate
import java.time.LocalDate
import java.time.YearMonth

data class SameDayGroup(
    val date: LocalDate,
    val dateLabel: String,
    val options: List<ImportCandidate>,
    val chosenId: String
)

data class ExistingDateConflict(
    val date: LocalDate,
    val dayOfMonth: Int,
    val dateLabel: String,
    val candidate: ImportCandidate,
    val replaceWithNew: Boolean = false
)

data class UndatedItem(
    val candidate: ImportCandidate,
    val assignedDate: LocalDate? = null
)

data class ClassifiedImportResult(
    val readyItems: List<ImportCandidate>,
    val sameDayGroups: List<SameDayGroup>,
    val existingConflicts: List<ExistingDateConflict>,
    val undatedItems: List<UndatedItem>,
    val outOfWindowItems: List<ImportCandidate>
)

object ImportClassifier {

    fun isInDateRange(date: LocalDate?, startDate: LocalDate, endDate: LocalDate): Boolean {
        if (date == null) return false
        return !date.isBefore(startDate) && !date.isAfter(endDate)
    }

    /**
     * Half-open interval [startMin, endMin): e.g. 07:59 and 11:00 are outside 08:00-11:00.
     */
    fun isInTimeWindow(minutesOfDay: Int?, startMin: Int, endMin: Int): Boolean {
        if (minutesOfDay == null) return false
        return minutesOfDay >= startMin && minutesOfDay < endMin
    }

    fun classify(
        candidates: List<ImportCandidate>,
        startDate: LocalDate,
        endDate: LocalDate,
        startMin: Int,
        endMin: Int,
        existingRecordedDays: Set<Int>,
        sameDayChosenIds: Map<LocalDate, String> = emptyMap(),
        replaceExistingDays: Set<Int> = emptySet(),
        undatedAssignedDates: Map<String, LocalDate> = emptyMap(),
        targetMonth: Int = endDate.monthValue
    ): ClassifiedImportResult {
        val undated = mutableListOf<UndatedItem>()
        val outOfWindow = mutableListOf<ImportCandidate>()
        val eligible = mutableListOf<ImportCandidate>()

        for (item in candidates) {
            if (item.date == null || item.minutesOfDay == null) {
                undated.add(
                    UndatedItem(
                        candidate = item,
                        assignedDate = undatedAssignedDates[item.id]
                    )
                )
                continue
            }

            if (!isInDateRange(item.date, startDate, endDate)) {
                continue
            }

            if (!isInTimeWindow(item.minutesOfDay, startMin, endMin)) {
                outOfWindow.add(item)
                continue
            }

            eligible.add(item)
        }

        val groupedByDate = eligible.groupBy { it.date!! }
        val sameDayGroups = mutableListOf<SameDayGroup>()
        val existingConflicts = mutableListOf<ExistingDateConflict>()
        val ready = mutableListOf<ImportCandidate>()

        groupedByDate.toSortedMap().forEach { (date, itemsOnDay) ->
            val picked = if (itemsOnDay.size > 1) {
                val chosenId = sameDayChosenIds[date]
                val resolved = itemsOnDay.firstOrNull { it.id == chosenId } ?: itemsOnDay.first()
                sameDayGroups.add(
                    SameDayGroup(
                        date = date,
                        dateLabel = resolved.dateLabel,
                        options = itemsOnDay,
                        chosenId = resolved.id
                    )
                )
                resolved
            } else {
                itemsOnDay.first()
            }

            val dayNum = date.dayOfMonth
            val conflictsWithRecorded = date.monthValue == targetMonth && existingRecordedDays.contains(dayNum)
            if (conflictsWithRecorded) {
                existingConflicts.add(
                    ExistingDateConflict(
                        date = date,
                        dayOfMonth = dayNum,
                        dateLabel = picked.dateLabel,
                        candidate = picked,
                        replaceWithNew = replaceExistingDays.contains(dayNum)
                    )
                )
            } else {
                ready.add(picked)
            }
        }

        return ClassifiedImportResult(
            readyItems = ready,
            sameDayGroups = sameDayGroups,
            existingConflicts = existingConflicts,
            undatedItems = undated,
            outOfWindowItems = outOfWindow
        )
    }

    /**
     * Filter-free classifier for directly selected photos: keeps every photo regardless of
     * date range or time-of-day, surfaces its EXIF date/time, and checks conflicts across months.
     */
    fun classifySelected(
        candidates: List<ImportCandidate>,
        existingRecordedByMonth: Map<String, Set<Int>>,
        sameDayChosenIds: Map<LocalDate, String> = emptyMap(),
        replaceExistingDates: Set<LocalDate> = emptySet(),
        undatedAssignedDates: Map<String, LocalDate> = emptyMap()
    ): ClassifiedImportResult {
        val undated = mutableListOf<UndatedItem>()
        val dated = mutableListOf<ImportCandidate>()

        for (item in candidates) {
            if (item.date == null) {
                undated.add(
                    UndatedItem(
                        candidate = item,
                        assignedDate = undatedAssignedDates[item.id]
                    )
                )
            } else {
                dated.add(item)
            }
        }

        val groupedByDate = dated.groupBy { it.date!! }
        val sameDayGroups = mutableListOf<SameDayGroup>()
        val existingConflicts = mutableListOf<ExistingDateConflict>()
        val ready = mutableListOf<ImportCandidate>()

        groupedByDate.toSortedMap().forEach { (date, itemsOnDay) ->
            val picked = if (itemsOnDay.size > 1) {
                val chosenId = sameDayChosenIds[date]
                val resolved = itemsOnDay.firstOrNull { it.id == chosenId } ?: itemsOnDay.first()
                sameDayGroups.add(
                    SameDayGroup(
                        date = date,
                        dateLabel = resolved.dateLabel,
                        options = itemsOnDay,
                        chosenId = resolved.id
                    )
                )
                resolved
            } else {
                itemsOnDay.first()
            }

            val dayNum = date.dayOfMonth
            val ymKey = YearMonth.from(date).toString()
            val conflictsWithRecorded = existingRecordedByMonth[ymKey]?.contains(dayNum) == true
            if (conflictsWithRecorded) {
                existingConflicts.add(
                    ExistingDateConflict(
                        date = date,
                        dayOfMonth = dayNum,
                        dateLabel = picked.dateLabel,
                        candidate = picked,
                        replaceWithNew = replaceExistingDates.contains(date)
                    )
                )
            } else {
                ready.add(picked)
            }
        }

        return ClassifiedImportResult(
            readyItems = ready,
            sameDayGroups = sameDayGroups,
            existingConflicts = existingConflicts,
            undatedItems = undated,
            outOfWindowItems = emptyList()
        )
    }
}
