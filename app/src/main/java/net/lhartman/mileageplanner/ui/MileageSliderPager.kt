package net.lhartman.mileageplanner.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch
import net.lhartman.mileageplanner.data.DayMileage
import net.lhartman.mileageplanner.data.WeekSummary
import net.lhartman.mileageplanner.data.getCurrentWeekNumber
import net.lhartman.mileageplanner.data.getNthMonday
import net.lhartman.mileageplanner.data.getNumberOfWeeks
import net.lhartman.mileageplanner.data.toWeekSummaries
import net.lhartman.mileageplanner.utils.getMonday
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.math.absoluteValue

@OptIn(PreviewOnly::class)
@Preview(showBackground = true)
@Composable
private fun MileageSliderPagerPreview() {
    ComposeLocalWrapper {
        MileageSliderPager(
            viewModel = MileageViewModelPreviewImpl(),
            initialState = MileageViewModel.INITIAL,
        )
    }
}

/**
 * @param initialState should be null so that function can be returned early and the pagerState is
 * not created until the first value is emitted from the flow. It is added as a param to allow the
 * Compose Preview to work.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MileageSliderPager(
    viewModel: MileageViewModel,
    modifier: Modifier = Modifier,
    initialState: List<DayMileage>? = null,
) {
    val allMileage = viewModel.getAllMileageValues().collectAsState(initial = initialState).value
        ?: return
    val showWeeklyChangeVisualization = viewModel.showWeeklyChangeVisualization.collectAsState().value

    val weekCount = allMileage.getNumberOfWeeks().toInt()
    val pagerState = rememberPagerState(
        // Adding 2 to page count to make an empty week at the beginning and end of the pager
        pageCount = { weekCount + 2 },
        // Offsetting initial page by 1 because `getCurrentWeekNumber` doesn't account for the
        // beginning page added to pageCount above
        initialPage = allMileage.getCurrentWeekNumber().toInt() + 1,
    )
    val coroutineScope = rememberCoroutineScope()
    val includeTrailingWeek = pagerState.currentPage == weekCount + 1
    val weekSummaries = if (showWeeklyChangeVisualization) {
        allMileage.toWeekSummaries(includeTrailingWeek = includeTrailingWeek)
    } else {
        emptyList()
    }
    val selectedChartIndex = if (pagerState.currentPage in 1..weekSummaries.size) {
        pagerState.currentPage - 1
    } else {
        -1
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showWeeklyChangeVisualization) {
            WeeklyTrendChart(
                summaries = weekSummaries,
                selectedIndex = selectedChartIndex,
                onSelectWeek = { index ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(index + 1)
                    }
                },
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }

        HorizontalPager(
            modifier = Modifier.fillMaxWidth(),
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 24.dp),
            pageSpacing = 8.dp,
        ) { page ->
            MileagePagerPage(
                page = page,
                pagerState = pagerState,
                allMileage = allMileage,
                weekSummaries = weekSummaries,
                viewModel = viewModel,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MileagePagerPage(
    page: Int,
    pagerState: PagerState,
    allMileage: List<DayMileage>,
    weekSummaries: List<WeekSummary>,
    viewModel: MileageViewModel,
) {
    Box(
        modifier = Modifier
            .graphicsLayer {
                // Calculate the absolute offset for the current page from the
                // scroll position. We use the absolute value which allows us to mirror
                // any effects for both directions
                val pageOffset =
                    ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue

                // We animate the alpha, between 50% and 100%
                alpha = lerp(
                    start = 0.75f, stop = 1f, fraction = 1f - pageOffset.coerceIn(0f, 1f)
                )
            }
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        // Offsetting by -1 because `getNthMonday` doesn't account for the beginning page added
        // to the pager's pageCount
        val paginatedMonday = allMileage.getNthMonday(page - 1)
            ?: LocalDate.now().getMonday().plusWeeks((page - 1).toLong())
        val previousWeekTotal = weekSummaries.getOrNull(page - 2)?.total ?: BigDecimal.ZERO
        val showWeekChangeIndicator = viewModel.showWeeklyChangeVisualization.collectAsState().value
        when {
            page == 0 -> NewWeekButton(viewModel, paginatedMonday, pagerState)
            else -> MileageSliderGroup(
                dayInWeek = paginatedMonday,
                viewModel = viewModel,
                previousWeekTotal = previousWeekTotal,
                showWeekChangeIndicator = showWeekChangeIndicator,
            )
        }
    }
}
