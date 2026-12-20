package net.lhartman.mileageplanner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.lhartman.mileageplanner.R
import net.lhartman.mileageplanner.data.WeekSummary
import net.lhartman.mileageplanner.data.calculateWeekChange
import net.lhartman.mileageplanner.data.toCleanPlainString
import net.lhartman.mileageplanner.ui.theme.MileagePlannerTheme
import java.math.BigDecimal
import java.time.LocalDate

private const val BAR_CORNER_RADIUS_DP = 6
private const val MIN_BAR_HEIGHT_DP = 4
private const val BAR_CHART_HEIGHT_DP = 84
private const val BAR_WIDTH_DP = 28
private const val BAR_ITEM_WIDTH_DP = 64

@Preview(showBackground = true)
@Composable
private fun WeeklyTrendChartPreview() {
    val start = LocalDate.of(2024, 7, 1)
    val totals = listOf(15, 18, 20, 24, 21)
    val summaries = totals.mapIndexed { index, total ->
        val prev = if (index == 0) BigDecimal.ZERO else BigDecimal.valueOf(totals[index - 1].toLong())
        val curr = BigDecimal.valueOf(total.toLong())
        WeekSummary(
            monday = start.plusWeeks(index.toLong()),
            total = curr,
            changeFromPrevious = calculateWeekChange(curr, prev),
        )
    }
    MileagePlannerTheme {
        WeeklyTrendChart(
            summaries = summaries,
            selectedIndex = 2,
            onSelectWeek = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
fun WeeklyTrendChart(
    summaries: List<WeekSummary>,
    selectedIndex: Int,
    onSelectWeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (summaries.isEmpty()) return

    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex, summaries.size) {
        if (selectedIndex in summaries.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    val maxTotal = summaries.maxOfOrNull { it.total.toFloat() }?.coerceAtLeast(1f) ?: 1f

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        itemsIndexed(
            items = summaries,
            key = { _, summary -> summary.monday.toEpochDay() },
        ) { index, summary ->
            WeeklyTrendBarItem(
                summary = summary,
                maxTotal = maxTotal,
                isSelected = index == selectedIndex,
                onClick = { onSelectWeek(index) },
            )
        }
    }
}

@Composable
private fun WeeklyTrendBarItem(
    summary: WeekSummary,
    maxTotal: Float,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val totalLabel = summary.total.toCleanPlainString()
    val dateLabel = summary.monday.format(dateTimeFormatter)
    val barDescription = stringResource(
        R.string.weekly_trend_bar_description,
        dateLabel,
        totalLabel,
    )
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.secondaryContainer
    val labelColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier
            .width(BAR_ITEM_WIDTH_DP.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = barDescription
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = totalLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = labelColor,
        )
        Canvas(
            modifier = Modifier
                .width(BAR_WIDTH_DP.dp)
                .height(BAR_CHART_HEIGHT_DP.dp),
        ) {
            val fraction = (summary.total.toFloat() / maxTotal).coerceIn(0f, 1f)
            val minHeightPx = MIN_BAR_HEIGHT_DP.dp.toPx()
            val barHeight = (size.height * fraction).coerceAtLeast(minHeightPx)
            val cornerRadiusPx = BAR_CORNER_RADIUS_DP.dp.toPx()

            drawRoundRect(
                color = if (isSelected) activeColor else inactiveColor,
                topLeft = Offset(x = 0f, y = size.height - barHeight),
                size = Size(width = size.width, height = barHeight),
                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            )
        }
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = labelColor,
        )
    }
}
