package net.lhartman.mileageplanner.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import net.lhartman.mileageplanner.data.DayMileage
import net.lhartman.mileageplanner.data.MileageRepository
import net.lhartman.mileageplanner.data.SettingsRepository
import net.lhartman.mileageplanner.utils.DAYS_IN_WEEK
import net.lhartman.mileageplanner.utils.getMonday
import net.lhartman.mileageplanner.utils.getSunday
import net.lhartman.mileageplanner.utils.getWeek
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MileageViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeMileageRepository
    private lateinit var settingsRepository: FakeSettingsRepository
    private lateinit var viewModel: MileageViewModelImpl

    private class FakeSettingsRepository(initialValue: Boolean = true) : SettingsRepository {
        private val _showWeeklyChangeVisualization = MutableStateFlow(initialValue)
        override val showWeeklyChangeVisualization: StateFlow<Boolean> =
            _showWeeklyChangeVisualization.asStateFlow()

        override fun setShowWeeklyChangeVisualization(enabled: Boolean) {
            _showWeeklyChangeVisualization.value = enabled
        }
    }

    private class FakeMileageRepository : MileageRepository {
        private val store = MutableStateFlow<Map<LocalDate, DayMileage>>(emptyMap())

        override fun getAllStream(): Flow<List<DayMileage>> {
            return store.map { map -> map.values.sortedBy { entry -> entry.day } }
        }

        override fun getDayMileage(date: LocalDate): Flow<DayMileage?> {
            return store.map { map -> map[date] }
        }

        override fun getWeekMileage(date: LocalDate): Flow<List<DayMileage>> {
            val start = date.getMonday()
            val end = date.getSunday()
            return store.map { map ->
                map.values
                    .filter { entry -> !entry.day.isBefore(start) && !entry.day.isAfter(end) }
                    .sortedBy { entry -> entry.day }
            }
        }

        override suspend fun insertDayMileage(vararg dayMileage: DayMileage) {
            val updated = store.value.toMutableMap()
            for (entry in dayMileage) {
                updated[entry.day] = entry
            }
            store.value = updated
        }

        override suspend fun updateDayMileage(dayMileage: DayMileage) {
            val updated = store.value.toMutableMap()
            updated[dayMileage.day] = dayMileage
            store.value = updated
        }

        override suspend fun deleteDayMileage(dayMileage: DayMileage) {
            val updated = store.value.toMutableMap()
            updated.remove(dayMileage.day)
            store.value = updated
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeMileageRepository()
        settingsRepository = FakeSettingsRepository()
        viewModel = MileageViewModelImpl(repository, settingsRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun copyAndClearWeek_updatesCopiedWeekStateFlow() {
        assertTrue(viewModel.copiedWeekStateFlow.value.isEmpty())

        val week = listOf(
            DayMileage(LocalDate.of(2024, 7, 15), BigDecimal("5")),
            DayMileage(LocalDate.of(2024, 7, 17), BigDecimal("8")),
        )
        viewModel.copyWeek(week)
        assertEquals(week, viewModel.copiedWeekStateFlow.value)

        viewModel.clearCopiedWeek()
        assertTrue(viewModel.copiedWeekStateFlow.value.isEmpty())
    }

    @Test
    fun pasteWeek_mapsCopiedWeekByDayOfWeekAndDefaultsMissingToZero() = runTest {
        val sourceMonday = LocalDate.of(2024, 7, 15)
        val sourceWednesday = LocalDate.of(2024, 7, 17)
        viewModel.copyWeek(
            listOf(
                DayMileage(sourceMonday, BigDecimal("6")),
                DayMileage(sourceWednesday, BigDecimal("10")),
            ),
        )

        val targetWeek = LocalDate.of(2024, 7, 22).getWeek()
        viewModel.pasteWeek(targetWeek)
        advanceUntilIdle()

        val saved = viewModel.getAllMileageValues().first()
        assertEquals(DAYS_IN_WEEK, saved.size)
        assertEquals(BigDecimal("6"), saved[0].mileage)
        assertEquals(BigDecimal.ZERO, saved[1].mileage)
        assertEquals(BigDecimal("10"), saved[2].mileage)
        assertEquals(BigDecimal.ZERO, saved[6].mileage)
    }

    @Test
    fun pasteWeek_emptyCopiedWeek_writesZeroForAllDays() = runTest {
        val targetWeek = LocalDate.of(2024, 7, 22).getWeek()
        viewModel.pasteWeek(targetWeek)
        advanceUntilIdle()

        val saved = viewModel.getAllMileageValues().first()
        assertEquals(DAYS_IN_WEEK, saved.size)
        assertEquals(targetWeek, saved.map { it.day })
        assertTrue(saved.all { it.mileage == BigDecimal.ZERO })
    }

    @Test
    fun getMileageValues_fillsMissingDaysInOrder() = runTest {
        val monday = LocalDate.of(2024, 7, 15)
        val thursday = LocalDate.of(2024, 7, 18)
        viewModel.updateMileage(
            DayMileage(monday, BigDecimal("4")),
            DayMileage(thursday, BigDecimal("9")),
        )
        advanceUntilIdle()

        val weekValues = viewModel.getMileageValues(LocalDate.of(2024, 7, 17)).first()

        assertEquals(DAYS_IN_WEEK, weekValues.size)
        assertEquals(monday.getWeek(), weekValues.map { it.day })
        assertEquals(BigDecimal("4"), weekValues[0].mileage)
        assertEquals(BigDecimal.ZERO, weekValues[1].mileage)
        assertEquals(BigDecimal.ZERO, weekValues[2].mileage)
        assertEquals(BigDecimal("9"), weekValues[3].mileage)
        assertEquals(BigDecimal.ZERO, weekValues[6].mileage)
    }

    @Test
    fun initialCompanion_returnsCurrentWeekWithZeroMileage() {
        val initial = MileageViewModel.INITIAL
        val expectedWeek = LocalDate.now().getWeek()

        assertEquals(DAYS_IN_WEEK, initial.size)
        assertEquals(expectedWeek, initial.map { it.day })
        assertTrue(initial.all { it.mileage == BigDecimal.ZERO })
    }

    @Test
    fun showWeeklyChangeVisualization_delegatesToSettingsRepository() {
        assertTrue(viewModel.showWeeklyChangeVisualization.value)

        viewModel.setShowWeeklyChangeVisualization(false)
        assertFalse(viewModel.showWeeklyChangeVisualization.value)
        assertFalse(settingsRepository.showWeeklyChangeVisualization.value)

        viewModel.setShowWeeklyChangeVisualization(true)
        assertTrue(viewModel.showWeeklyChangeVisualization.value)
        assertTrue(settingsRepository.showWeeklyChangeVisualization.value)
    }
}
