package net.lhartman.mileageplanner.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class LocalDateTest {

    @Test
    fun getMonday_fromMonday_returnsSameDate() {
        val monday = LocalDate.of(2024, 7, 15)
        assertEquals(monday, monday.getMonday())
    }

    @Test
    fun getMonday_fromMidWeekAndSunday_returnsWeekMonday() {
        val expectedMonday = LocalDate.of(2024, 7, 15)
        assertEquals(expectedMonday, LocalDate.of(2024, 7, 17).getMonday())
        assertEquals(expectedMonday, LocalDate.of(2024, 7, 21).getMonday())
    }

    @Test
    fun getMonday_acrossYearBoundary_returnsPreviousYearMonday() {
        val wednesday = LocalDate.of(2025, 1, 1)
        assertEquals(LocalDate.of(2024, 12, 30), wednesday.getMonday())
    }

    @Test
    fun getSunday_fromMondayMidWeekAndSunday_returnsWeekSunday() {
        val expectedSunday = LocalDate.of(2024, 7, 21)
        assertEquals(expectedSunday, LocalDate.of(2024, 7, 15).getSunday())
        assertEquals(expectedSunday, LocalDate.of(2024, 7, 18).getSunday())
        assertEquals(expectedSunday, expectedSunday.getSunday())
    }

    @Test
    fun getWeek_returnsSevenConsecutiveDaysMondayToSunday() {
        val thursday = LocalDate.of(2024, 7, 18)
        val week = thursday.getWeek()

        assertEquals(DAYS_IN_WEEK, week.size)
        assertEquals(LocalDate.of(2024, 7, 15), week.first())
        assertEquals(LocalDate.of(2024, 7, 21), week.last())
        assertEquals(DayOfWeek.MONDAY, week.first().dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, week.last().dayOfWeek)
        week.forEachIndexed { index, date ->
            assertEquals(LocalDate.of(2024, 7, 15).plusDays(index.toLong()), date)
        }
    }

    @Test
    fun getShortDisplayName_matchesDefaultLocaleShortStandalone() {
        val wednesday = LocalDate.of(2024, 7, 17)
        val expected = DayOfWeek.WEDNESDAY.getDisplayName(
            TextStyle.SHORT_STANDALONE,
            Locale.getDefault(),
        )
        assertEquals(expected, wednesday.getShortDisplayName())
    }
}
