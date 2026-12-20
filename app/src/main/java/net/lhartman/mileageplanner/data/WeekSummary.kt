package net.lhartman.mileageplanner.data

import net.lhartman.mileageplanner.utils.getMonday
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

private const val PERCENT_MULTIPLIER = 100L
private const val LARGE_JUMP_THRESHOLD_PERCENT = 10

enum class WeekChangeType {
    HIDDEN,
    FLAT,
    INCREASE_MODERATE,
    INCREASE_LARGE,
    DECREASE,
}

data class WeekChange(
    val delta: BigDecimal,
    val percentChange: Int?,
    val type: WeekChangeType,
) {
    fun formatLabel(): String? {
        if (type == WeekChangeType.HIDDEN) return null
        val formattedDelta = formatSignedDecimal(delta)
        return if (percentChange != null) {
            val sign = if (percentChange > 0) "+" else ""
            "$sign$percentChange% ($formattedDelta)"
        } else {
            formattedDelta
        }
    }
}

data class WeekSummary(
    val monday: LocalDate,
    val total: BigDecimal,
    val changeFromPrevious: WeekChange,
)

fun BigDecimal.toCleanPlainString(): String {
    val stripped = stripTrailingZeros()
    return if (stripped.scale() < 0) {
        stripped.setScale(0).toPlainString()
    } else {
        stripped.toPlainString()
    }
}

private fun formatSignedDecimal(value: BigDecimal): String {
    val plain = value.toCleanPlainString()
    return if (value > BigDecimal.ZERO) "+$plain" else plain
}

fun calculateWeekChange(
    currentTotal: BigDecimal,
    previousTotal: BigDecimal,
): WeekChange {
    val currentIsZero = currentTotal.compareTo(BigDecimal.ZERO) == 0
    val previousIsZero = previousTotal.compareTo(BigDecimal.ZERO) == 0

    return when {
        currentIsZero && previousIsZero -> WeekChange(
            delta = BigDecimal.ZERO,
            percentChange = null,
            type = WeekChangeType.HIDDEN,
        )
        previousIsZero -> WeekChange(
            delta = currentTotal,
            percentChange = null,
            type = WeekChangeType.INCREASE_MODERATE,
        )
        else -> {
            val delta = currentTotal - previousTotal
            val percent = delta
                .multiply(BigDecimal.valueOf(PERCENT_MULTIPLIER))
                .divide(previousTotal, 0, RoundingMode.HALF_UP)
                .toInt()
            val type = when {
                delta.compareTo(BigDecimal.ZERO) == 0 -> WeekChangeType.FLAT
                delta < BigDecimal.ZERO -> WeekChangeType.DECREASE
                percent > LARGE_JUMP_THRESHOLD_PERCENT -> WeekChangeType.INCREASE_LARGE
                else -> WeekChangeType.INCREASE_MODERATE
            }
            WeekChange(
                delta = delta,
                percentChange = percent,
                type = type,
            )
        }
    }
}

fun List<DayMileage>.toWeekSummaries(
    includeTrailingWeek: Boolean = false,
): List<WeekSummary> {
    val totalsByMonday = groupBy { it.day.getMonday() }
        .mapValues { (_, entries) ->
            entries.fold(BigDecimal.ZERO) { acc, entry -> acc + entry.mileage }
        }
    val first = firstOrNull()
    val baseMonday = if (first == null) LocalDate.now().getMonday() else first.day.getMonday()
    val weekCount = getNumberOfWeeks().toInt()
    val totalWeeks = if (includeTrailingWeek) weekCount + 1 else weekCount

    return List(totalWeeks) { index ->
        val monday = baseMonday.plusWeeks(index.toLong())
        val currentTotal = totalsByMonday[monday] ?: BigDecimal.ZERO
        val previousTotal = if (index == 0) {
            BigDecimal.ZERO
        } else {
            totalsByMonday[monday.minusWeeks(1)] ?: BigDecimal.ZERO
        }
        WeekSummary(
            monday = monday,
            total = currentTotal,
            changeFromPrevious = calculateWeekChange(currentTotal, previousTotal),
        )
    }
}
