package net.lhartman.mileageplanner.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun fromTimestamp_null_returnsNull() {
        assertNull(converters.fromTimestamp(null))
    }

    @Test
    fun dateToTimestamp_null_returnsNull() {
        assertNull(converters.dateToTimestamp(null))
    }

    @Test
    fun dateTimestamp_roundTrip_preservesDate() {
        val date = LocalDate.of(2024, 7, 15)
        val timestamp = converters.dateToTimestamp(date)
        assertEquals(date.toEpochDay(), timestamp)
        assertEquals(date, converters.fromTimestamp(timestamp))
    }

    @Test
    fun mileageFromInt_null_returnsNull() {
        assertNull(converters.mileageFromInt(null))
    }

    @Test
    fun intFromMileage_null_returnsNull() {
        assertNull(converters.intFromMileage(null))
    }

    @Test
    fun mileageFromInt_preservesWholeNumbersAndTenths() {
        assertEquals(BigDecimal.ZERO, converters.mileageFromInt(0))
        assertEquals(BigDecimal.valueOf(5), converters.mileageFromInt(50))
        assertEquals(BigDecimal.TEN, converters.mileageFromInt(100))
        assertEquals(BigDecimal("2.5"), converters.mileageFromInt(25))
        assertEquals(BigDecimal("12.5"), converters.mileageFromInt(125))
    }

    @Test
    fun mileage_roundTrip_preservesWholeAndFractionalValues() {
        val values = listOf(
            BigDecimal.ZERO,
            BigDecimal.valueOf(3),
            BigDecimal.TEN,
            BigDecimal("2.5"),
            BigDecimal("12.5"),
        )
        for (mileage in values) {
            val encoded = converters.intFromMileage(mileage)
            assertEquals(mileage, converters.mileageFromInt(encoded))
        }
    }

    @Test
    fun intFromMileage_scalesByTen() {
        assertEquals(0, converters.intFromMileage(BigDecimal.ZERO))
        assertEquals(125, converters.intFromMileage(BigDecimal("12.5")))
        assertEquals(50, converters.intFromMileage(BigDecimal.valueOf(5)))
    }
}
