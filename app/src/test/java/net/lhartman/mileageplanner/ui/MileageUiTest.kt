package net.lhartman.mileageplanner.ui

import android.app.Application
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import net.lhartman.mileageplanner.data.DayMileage
import net.lhartman.mileageplanner.ui.theme.MileagePlannerTheme
import net.lhartman.mileageplanner.utils.getMonday
import net.lhartman.mileageplanner.utils.getShortDisplayName
import net.lhartman.mileageplanner.utils.getWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class MileageUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private class FakeUiMileageViewModel(
        initialEntries: List<DayMileage> = emptyList(),
        initialShowWeeklyChangeVisualization: Boolean = true,
    ) : MileageViewModel {
        private val entries = MutableStateFlow(initialEntries.associateBy { it.day })
        private val _copiedWeek = MutableStateFlow<List<DayMileage>>(emptyList())
        override val copiedWeekStateFlow: StateFlow<List<DayMileage>> = _copiedWeek.asStateFlow()

        private val _showWeeklyChangeVisualization =
            MutableStateFlow(initialShowWeeklyChangeVisualization)
        override val showWeeklyChangeVisualization: StateFlow<Boolean> =
            _showWeeklyChangeVisualization.asStateFlow()

        var pastedWeeksCount: Int = 0
        val updatedEntries = mutableListOf<DayMileage>()

        override fun setShowWeeklyChangeVisualization(enabled: Boolean) {
            _showWeeklyChangeVisualization.value = enabled
        }

        override fun copyWeek(week: List<DayMileage>) {
            _copiedWeek.value = week
        }

        override fun pasteWeek(week: List<LocalDate>) {
            pastedWeeksCount++
            val updated = entries.value.toMutableMap()
            for (day in week) {
                val mileage = _copiedWeek.value
                    .firstOrNull { it.day.dayOfWeek == day.dayOfWeek }?.mileage ?: BigDecimal.ZERO
                updated[day] = DayMileage(day, mileage)
            }
            entries.value = updated
        }

        override fun clearCopiedWeek() {
            _copiedWeek.value = emptyList()
        }

        override fun getAllMileageValues(): Flow<List<DayMileage>> {
            return entries.map { map -> map.values.sortedBy { it.day } }
        }

        override fun getMileageValues(date: LocalDate): Flow<List<DayMileage>> {
            val week = date.getWeek()
            return entries.map { map ->
                week.map { day -> map[day] ?: DayMileage(day, BigDecimal.ZERO) }
            }
        }

        override fun updateMileage(vararg dayMileage: DayMileage) {
            val updated = entries.value.toMutableMap()
            for (entry in dayMileage) {
                updated[entry.day] = entry
                updatedEntries.add(entry)
            }
            entries.value = updated
        }
    }

    @Test
    fun mileageSlider_displaysDayLabelAndIntegerValue() {
        val date = LocalDate.of(2024, 7, 17)
        composeTestRule.setContent {
            MileagePlannerTheme {
                MileageSlider(
                    dayMileage = DayMileage(date, BigDecimal("7")),
                    sliderMax = 26,
                    onValueChanged = {},
                )
            }
        }

        composeTestRule.onNodeWithText(date.getShortDisplayName()).assertIsDisplayed()
        composeTestRule.onNodeWithText("7").assertIsDisplayed()
    }

    @Test
    fun mileageSliderGroup_displaysWeekRangeTotalAndDisabledPasteInitially() {
        val monday = LocalDate.of(2024, 7, 15)
        val viewModel = FakeUiMileageViewModel(
            listOf(
                DayMileage(monday, BigDecimal("5")),
                DayMileage(monday.plusDays(2), BigDecimal("10")),
            ),
        )

        composeTestRule.setContent {
            MileagePlannerTheme {
                ComposeLocalWrapper {
                    MileageSliderGroup(dayInWeek = monday, viewModel = viewModel)
                }
            }
        }

        composeTestRule.onNodeWithText("Jul 15 to Jul 21").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total: 15").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Copy week").assertIsEnabled()
        composeTestRule.onNodeWithContentDescription("Pastes copied week").assertIsNotEnabled()
    }

    @Test
    fun mainComposable_copyAndPaste_showsSnackbarsAndUpdatesState() {
        val thisMonday = LocalDate.now().getMonday()
        val viewModel = FakeUiMileageViewModel(
            listOf(
                DayMileage(thisMonday, BigDecimal("6")),
                DayMileage(thisMonday.plusDays(1), BigDecimal("4")),
            ),
        )

        composeTestRule.setContent {
            MileagePlannerTheme {
                MainComposable(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("Total: 10").assertIsDisplayed()
        composeTestRule.onAllNodesWithContentDescription("Copy week").onFirst().performClick()
        composeTestRule.onNodeWithText("Week copied!").assertIsDisplayed()
        composeTestRule.onAllNodesWithContentDescription("Pastes copied week")
            .onFirst()
            .assertIsEnabled()

        composeTestRule.onAllNodesWithContentDescription("Pastes copied week")
            .onFirst()
            .performClick()
        composeTestRule.onNodeWithText("Week pasted!").assertIsDisplayed()
        composeTestRule.onNodeWithText("Undo").assertIsDisplayed()
        assertEquals(1, viewModel.pastedWeeksCount)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun newWeekButton_click_insertsZeroMileageAndScrollsToPageOne() {
        val monday = LocalDate.of(2024, 7, 8)
        val viewModel = FakeUiMileageViewModel()
        lateinit var pagerState: PagerState

        composeTestRule.setContent {
            pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
            MileagePlannerTheme {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    if (page == 0) {
                        NewWeekButton(
                            viewModel = viewModel,
                            paginatedMonday = monday,
                            pagerState = pagerState,
                        )
                    }
                }
            }
        }

        composeTestRule.onNode(hasClickAction()).performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf(DayMileage(monday, BigDecimal.ZERO)), viewModel.updatedEntries)
        assertEquals(1, pagerState.currentPage)
    }

    @Test
    fun mileageSliderGroup_displaysWeekOverWeekChangeIndicator() {
        val monday = LocalDate.of(2024, 7, 22)
        val viewModel = FakeUiMileageViewModel(
            listOf(
                DayMileage(monday, BigDecimal("10")),
                DayMileage(monday.plusDays(1), BigDecimal("13")),
            ),
        )

        composeTestRule.setContent {
            MileagePlannerTheme {
                ComposeLocalWrapper {
                    MileageSliderGroup(
                        dayInWeek = monday,
                        viewModel = viewModel,
                        previousWeekTotal = BigDecimal("20"),
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Total: 23").assertIsDisplayed()
        composeTestRule.onNodeWithText("+15% (+3)").assertIsDisplayed()
    }

    @Test
    fun mainComposable_tapWeeklyTrendChartBar_scrollsPagerToWeek() {
        val thisMonday = LocalDate.now().getMonday()
        val lastMonday = thisMonday.minusWeeks(1)
        val viewModel = FakeUiMileageViewModel(
            listOf(
                DayMileage(lastMonday, BigDecimal("20")),
                DayMileage(thisMonday, BigDecimal("24")),
            ),
        )

        composeTestRule.setContent {
            MileagePlannerTheme {
                MainComposable(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("Total: 24").assertIsDisplayed()
        composeTestRule.onNodeWithText("+20% (+4)").assertIsDisplayed()

        val lastWeekBarLabel = "Week of ${lastMonday.format(dateTimeFormatter)}, total 20"
        composeTestRule.onNodeWithContentDescription(lastWeekBarLabel).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Total: 20").assertIsDisplayed()
        composeTestRule.onNodeWithText("+20").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_displaysToggleAndInvokesCallbacks() {
        var toggledValue: Boolean? = null
        var navigatedBack = false

        composeTestRule.setContent {
            MileagePlannerTheme {
                SettingsScreen(
                    showWeeklyChangeVisualization = true,
                    onShowWeeklyChangeVisualizationChange = { toggledValue = it },
                    onNavigateBack = { navigatedBack = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Weekly change visualization")
            .assertIsDisplayed()
            .assertIsOn()
            .performClick()
        assertEquals(false, toggledValue)

        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(navigatedBack)
    }

    @Test
    fun mileageSliderGroup_hidesWeekChangeIndicatorWhenDisabled() {
        val monday = LocalDate.of(2024, 7, 22)
        val viewModel = FakeUiMileageViewModel(
            listOf(
                DayMileage(monday, BigDecimal("10")),
                DayMileage(monday.plusDays(1), BigDecimal("13")),
            ),
        )

        composeTestRule.setContent {
            MileagePlannerTheme {
                ComposeLocalWrapper {
                    MileageSliderGroup(
                        dayInWeek = monday,
                        viewModel = viewModel,
                        previousWeekTotal = BigDecimal("20"),
                        showWeekChangeIndicator = false,
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Total: 23").assertIsDisplayed()
        composeTestRule.onNodeWithText("+15% (+3)").assertDoesNotExist()
    }

    @Test
    fun mainComposable_toggleWeeklyChangeVisualizationInSettings_hidesAndRestoresVisualization() {
        val thisMonday = LocalDate.now().getMonday()
        val lastMonday = thisMonday.minusWeeks(1)
        val lastWeekBarLabel = "Week of ${lastMonday.format(dateTimeFormatter)}, total 20"
        val viewModel = FakeUiMileageViewModel(
            listOf(
                DayMileage(lastMonday, BigDecimal("20")),
                DayMileage(thisMonday, BigDecimal("24")),
            ),
        )

        composeTestRule.setContent {
            MileagePlannerTheme {
                MainComposable(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("Total: 24").assertIsDisplayed()
        composeTestRule.onNodeWithText("+20% (+4)").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(lastWeekBarLabel).assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription("Settings").performClick()
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Weekly change visualization")
            .assertIsOn()
            .performClick()
        composeTestRule.onNodeWithText("Weekly change visualization").assertIsOff()
        assertFalse(viewModel.showWeeklyChangeVisualization.value)

        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.onNodeWithText("Total: 24").assertIsDisplayed()
        composeTestRule.onNodeWithText("+20% (+4)").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(lastWeekBarLabel).assertDoesNotExist()

        composeTestRule.onNodeWithContentDescription("Settings").performClick()
        composeTestRule.onNodeWithText("Weekly change visualization")
            .assertIsOff()
            .performClick()
        assertTrue(viewModel.showWeeklyChangeVisualization.value)

        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.onNodeWithText("Total: 24").assertIsDisplayed()
        composeTestRule.onNodeWithText("+20% (+4)").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(lastWeekBarLabel).assertIsDisplayed()
    }
}
