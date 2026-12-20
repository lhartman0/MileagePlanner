package net.lhartman.mileageplanner.data

import net.lhartman.mileageplanner.utils.getMonday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class DayMileageTest {

    @Test
    fun dayMileage_properties_arePreserved() {
        val date = LocalDate.of(2024, 7, 15)
        val mileage = BigDecimal("6.5")
        val entry = DayMileage(day = date, mileage = mileage)

        assertEquals(date, entry.day)
        assertEquals(mileage, entry.mileage)
    }

    @Test
    fun getNumberOfWeeks_emptyOrSingleItem_returnsOne() {
        assertEquals(1L, emptyList<DayMileage>().getNumberOfWeeks())
        val single = listOf(DayMileage(LocalDate.of(2024, 7, 15), BigDecimal.TEN))
        assertEquals(1L, single.getNumberOfWeeks())
    }

    @Test
    fun getNumberOfWeeks_sameWeek_returnsOne() {
        val items = listOf(
            DayMileage(LocalDate.of(2024, 7, 15), BigDecimal.ONE),
            DayMileage(LocalDate.of(2024, 7, 21), BigDecimal.TEN),
        )
        assertEquals(1L, items.getNumberOfWeeks())
    }

    @Test
    fun getNumberOfWeeks_spanningMultipleWeeks_countsInclusiveWeeks() {
        val items = listOf(
            DayMileage(LocalDate.of(2024, 7, 21), BigDecimal.ONE),
            DayMileage(LocalDate.of(2024, 7, 22), BigDecimal.ONE),
        )
        assertEquals(2L, items.getNumberOfWeeks())

        val fourWeeks = listOf(
            DayMileage(LocalDate.of(2024, 7, 17), BigDecimal.ONE),
            DayMileage(LocalDate.of(2024, 8, 9), BigDecimal.ONE),
        )
        assertEquals(4L, fourWeeks.getNumberOfWeeks())
    }

    @Test
    fun getNthMonday_emptyList_returnsNull() {
        assertNull(emptyList<DayMileage>().getNthMonday(0))
    }

    @Test
    fun getNthMonday_nonEmptyList_returnsOffsetMonday() {
        val items = listOf(DayMileage(LocalDate.of(2024, 7, 17), BigDecimal.ONE))
        assertEquals(LocalDate.of(2024, 7, 15), items.getNthMonday(0))
        assertEquals(LocalDate.of(2024, 7, 29), items.getNthMonday(2))
        assertEquals(LocalDate.of(2024, 7, 8), items.getNthMonday(-1))
    }

    @Test
    fun getCurrentWeekNumber_emptyList_returnsZero() {
        assertEquals(0L, emptyList<DayMileage>().getCurrentWeekNumber())
    }

    @Test
    fun getCurrentWeekNumber_relativeToToday_returnsWeekOffset() {
        val thisMonday = LocalDate.now().getMonday()
        val sameWeek = listOf(DayMileage(thisMonday.plusDays(2), BigDecimal.ONE))
        val twoWeeksAgo = listOf(DayMileage(thisMonday.minusWeeks(2).plusDays(3), BigDecimal.ONE))
        val oneWeekAhead = listOf(DayMileage(thisMonday.plusWeeks(1), BigDecimal.ONE))

        assertEquals(0L, sameWeek.getCurrentWeekNumber())
        assertEquals(2L, twoWeeksAgo.getCurrentWeekNumber())
        assertEquals(-1L, oneWeekAhead.getCurrentWeekNumber())
    }
}
