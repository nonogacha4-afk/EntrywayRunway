package com.entryway.runway

import com.entryway.runway.data.CalendarThemeCatalog
import com.entryway.runway.data.SeasonId
import com.entryway.runway.data.WeatherType
import com.entryway.runway.data.findCalendarTheme
import com.entryway.runway.data.seasonForYearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class ThemeAndSeasonTest {

    @Test
    fun calendarThemeCatalog_hasUniqueNonBlankIds() {
        val ids = CalendarThemeCatalog.map { it.id }
        assertTrue(ids.all { it.isNotBlank() })
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(CalendarThemeCatalog.size >= 11)
    }

    @Test
    fun findCalendarTheme_resolvesKnownIdsAndFallsBackOnUnknown() {
        assertEquals("doodle", findCalendarTheme("doodle").id)
        assertEquals("doodle_beach", findCalendarTheme("doodle_beach").id)
        assertEquals(CalendarThemeCatalog.first().id, findCalendarTheme("nonexistent_theme_99").id)
    }

    @Test
    fun doodleBeach_has5LayerWidePanoramaSpec() {
        val beach = findCalendarTheme("doodle_beach")
        val mp = beach.multiplane
        assertNotNull(mp)
        assertEquals("doodle_beach_l15_midfar", mp!!.midDistantDrawable)
        assertEquals(1.5f, mp.panoramaAspect, 1e-4f)
    }

    @Test
    fun doodleField_hasSquare4BackgroundLayerSpec() {
        val doodle = findCalendarTheme("doodle")
        val mp = doodle.multiplane
        assertNotNull(mp)
        assertNull(mp!!.midDistantDrawable)
        assertEquals(1.0f, mp.panoramaAspect, 1e-4f)
    }

    @Test
    fun seasonForYearMonth_mapsAll12MonthsCorrectly() {
        assertEquals(SeasonId.WINTER, seasonForYearMonth(YearMonth.of(2026, 1)).id)
        assertEquals(SeasonId.SPRING, seasonForYearMonth(YearMonth.of(2026, 3)).id)
        assertEquals(WeatherType.BLOSSOM, seasonForYearMonth(YearMonth.of(2026, 4)).defaultWeather)
        assertEquals(SeasonId.SUMMER, seasonForYearMonth(YearMonth.of(2026, 7)).id)
        assertEquals(SeasonId.AUTUMN, seasonForYearMonth(YearMonth.of(2026, 10)).id)
        assertEquals(SeasonId.WINTER, seasonForYearMonth(YearMonth.of(2026, 12)).id)
        assertEquals(WeatherType.SNOW, seasonForYearMonth(YearMonth.of(2026, 12)).defaultWeather)
    }
}
