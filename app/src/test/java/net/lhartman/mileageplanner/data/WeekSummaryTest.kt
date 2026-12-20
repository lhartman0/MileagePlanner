package net.lhartman.mileageplanner.data

import net.lhartman.mileageplanner.utils.getMonday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class WeekSummaryTest {

    @Test
    fun toCleanPlainString_stripsTrailingZerosWithoutScientificNotation() {
        assertEquals("0", BigDecimal("0.0").toCleanPlainString())
        assertEquals("10", BigDecimal("10.0").toCleanPlainString())
        assertEquals("12.5", BigDecimal("12.50").toCleanPlainString())
        assertEquals("-3", BigDecimal("-3.0").toCleanPlainString())
    }

    @Test
    fun calculateWeekChange_bothZero_isHidden() {
        val change = calculateWeekChange(BigDecimal.ZERO, BigDecimal.ZERO)
        assertEquals(WeekChangeType.HIDDEN, change.type)
        assertEquals(BigDecimal.ZERO, change.delta)
        assertNull(change.percentChange)
        assertNull(change.formatLabel())
    }

    @Test
    fun calculateWeekChange_fromZeroToPositive_usesRawDeltaFallback() {
        val change = calculateWeekChange(BigDecimal("21"), BigDecimal.ZERO)
        assertEquals(WeekChangeType.INCREASE_MODERATE, change.type)
        assertNull(change.percentChange)
        assertEquals("+21", change.formatLabel())
    }

    @Test
    fun calculateWeekChange_flat_formatsZeroPercent() {
        val change = calculateWeekChange(BigDecimal("20"), BigDecimal("20"))
        assertEquals(WeekChangeType.FLAT, change.type)
        assertEquals(0, change.percentChange)
        assertEquals("0% (0)", change.formatLabel())
    }

    @Test
    fun calculateWeekChange_upToTenPercentIncrease_isModerate() {
        val exactTen = calculateWeekChange(BigDecimal("22"), BigDecimal("20"))
        assertEquals(WeekChangeType.INCREASE_MODERATE, exactTen.type)
        assertEquals(10, exactTen.percentChange)
        assertEquals("+10% (+2)", exactTen.formatLabel())

        val fivePercent = calculateWeekChange(BigDecimal("21"), BigDecimal("20"))
        assertEquals(WeekChangeType.INCREASE_MODERATE, fivePercent.type)
        assertEquals("+5% (+1)", fivePercent.formatLabel())
    }

    @Test
    fun calculateWeekChange_overTenPercentIncrease_isLargeJump() {
        val elevenPercent = calculateWeekChange(BigDecimal("111"), BigDecimal("100"))
        assertEquals(WeekChangeType.INCREASE_LARGE, elevenPercent.type)
        assertEquals(11, elevenPercent.percentChange)
        assertEquals("+11% (+11)", elevenPercent.formatLabel())

        val fifteenPercent = calculateWeekChange(BigDecimal("23"), BigDecimal("20"))
        assertEquals(WeekChangeType.INCREASE_LARGE, fifteenPercent.type)
        assertEquals("+15% (+3)", fifteenPercent.formatLabel())
    }

    @Test
    fun calculateWeekChange_decrease_formatsNegativePercentAndDelta() {
        val decrease = calculateWeekChange(BigDecimal("15"), BigDecimal("20"))
        assertEquals(WeekChangeType.DECREASE, decrease.type)
        assertEquals(-25, decrease.percentChange)
        assertEquals("-25% (-5)", decrease.formatLabel())

        val toZero = calculateWeekChange(BigDecimal.ZERO, BigDecimal("12.5"))
        assertEquals(WeekChangeType.DECREASE, toZero.type)
        assertEquals(-100, toZero.percentChange)
        assertEquals("-100% (-12.5)", toZero.formatLabel())
    }

    @Test
    fun toWeekSummaries_emptyList_returnsCurrentWeekWithHiddenChange() {
        val summaries = emptyList<DayMileage>().toWeekSummaries()
        assertEquals(1, summaries.size)
        assertEquals(LocalDate.now().getMonday(), summaries[0].monday)
        assertEquals(BigDecimal.ZERO, summaries[0].total)
        assertEquals(WeekChangeType.HIDDEN, summaries[0].changeFromPrevious.type)
    }

    @Test
    fun toWeekSummaries_spansGapsAndOptionallyIncludesTrailingWeek() {
        val week1Mon = LocalDate.of(2024, 7, 15)
        val week3Wed = LocalDate.of(2024, 7, 31)
        val entries = listOf(
            DayMileage(week1Mon, BigDecimal("10")),
            DayMileage(week1Mon.plusDays(2), BigDecimal("10")),
            DayMileage(week3Wed, BigDecimal("25")),
        )

        val summaries = entries.toWeekSummaries(includeTrailingWeek = true)
        assertEquals(4, summaries.size)
        assertEquals(week1Mon, summaries[0].monday)
        assertEquals(BigDecimal("20"), summaries[0].total)
        assertEquals("+20", summaries[0].changeFromPrevious.formatLabel())

        assertEquals(week1Mon.plusWeeks(1), summaries[1].monday)
        assertEquals(BigDecimal.ZERO, summaries[1].total)
        assertEquals("-100% (-20)", summaries[1].changeFromPrevious.formatLabel())

        assertEquals(week1Mon.plusWeeks(2), summaries[2].monday)
        assertEquals(BigDecimal("25"), summaries[2].total)
        assertEquals("+25", summaries[2].changeFromPrevious.formatLabel())

        assertEquals(week1Mon.plusWeeks(3), summaries[3].monday)
        assertEquals(BigDecimal.ZERO, summaries[3].total)
        assertEquals("-100% (-25)", summaries[3].changeFromPrevious.formatLabel())
    }

    @Test
    fun toWeekSummaries_withoutTrailingWeek_excludesTrailingWeek() {
        val week1Mon = LocalDate.of(2024, 7, 15)
        val entries = listOf(
            DayMileage(week1Mon, BigDecimal("6")),
            DayMileage(week1Mon, BigDecimal("4")),
            DayMileage(week1Mon.plusWeeks(1), BigDecimal("12")),
        )

        val summaries = entries.toWeekSummaries(includeTrailingWeek = false)
        assertEquals(2, summaries.size)
        assertEquals(BigDecimal("10"), summaries[0].total)
        assertEquals(BigDecimal("12"), summaries[1].total)
        assertEquals(BigDecimal("2"), summaries[1].changeFromPrevious.delta)
    }
}
