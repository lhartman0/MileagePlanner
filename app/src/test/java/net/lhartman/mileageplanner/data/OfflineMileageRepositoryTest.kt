package net.lhartman.mileageplanner.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class OfflineMileageRepositoryTest {

    private class FakeDayMileageDao : DayMileageDao {
        private val items = MutableStateFlow<Map<LocalDate, DayMileage>>(emptyMap())
        var lastWeekQueryRange: Pair<LocalDate, LocalDate>? = null

        override suspend fun insert(vararg dayMileage: DayMileage) {
            val updated = items.value.toMutableMap()
            for (entry in dayMileage) {
                updated[entry.day] = entry
            }
            items.value = updated
        }

        override suspend fun update(dayMileage: DayMileage) {
            val updated = items.value.toMutableMap()
            updated[dayMileage.day] = dayMileage
            items.value = updated
        }

        override suspend fun delete(dayMileage: DayMileage) {
            val updated = items.value.toMutableMap()
            updated.remove(dayMileage.day)
            items.value = updated
        }

        override fun getDayMileage(date: LocalDate): Flow<DayMileage> {
            return items.map { map -> map.getValue(date) }
        }

        override fun getWeekMileage(
            startOfWeek: LocalDate,
            endOfWeek: LocalDate,
        ): Flow<List<DayMileage>> {
            lastWeekQueryRange = startOfWeek to endOfWeek
            return items.map { map ->
                map.values
                    .filter { entry -> !entry.day.isBefore(startOfWeek) && !entry.day.isAfter(endOfWeek) }
                    .sortedBy { entry -> entry.day }
            }
        }

        override fun getAllDays(): Flow<List<DayMileage>> {
            return items.map { map -> map.values.sortedBy { entry -> entry.day } }
        }
    }

    @Test
    fun insertUpdateDeleteAndGetAll_delegatesToDao() = runTest {
        val dao = FakeDayMileageDao()
        val repository = OfflineMileageRepository(dao)

        val monday = DayMileage(LocalDate.of(2024, 7, 15), BigDecimal("5"))
        val tuesday = DayMileage(LocalDate.of(2024, 7, 16), BigDecimal("3"))

        repository.insertDayMileage(monday, tuesday)
        assertEquals(listOf(monday, tuesday), repository.getAllStream().first())
        assertEquals(monday, repository.getDayMileage(monday.day).first())

        val updatedMonday = DayMileage(monday.day, BigDecimal("8"))
        repository.updateDayMileage(updatedMonday)
        assertEquals(updatedMonday, repository.getDayMileage(monday.day).first())

        repository.deleteDayMileage(tuesday)
        assertEquals(listOf(updatedMonday), repository.getAllStream().first())
    }

    @Test
    fun getWeekMileage_queriesMondayThroughSunday() = runTest {
        val dao = FakeDayMileageDao()
        val repository = OfflineMileageRepository(dao)

        val previousSunday = DayMileage(LocalDate.of(2024, 7, 14), BigDecimal("4"))
        val monday = DayMileage(LocalDate.of(2024, 7, 15), BigDecimal("5"))
        val sunday = DayMileage(LocalDate.of(2024, 7, 21), BigDecimal("10"))
        val nextMonday = DayMileage(LocalDate.of(2024, 7, 22), BigDecimal("6"))
        repository.insertDayMileage(previousSunday, monday, sunday, nextMonday)

        val wednesday = LocalDate.of(2024, 7, 17)
        val result = repository.getWeekMileage(wednesday).first()

        assertEquals(LocalDate.of(2024, 7, 15) to LocalDate.of(2024, 7, 21), dao.lastWeekQueryRange)
        assertEquals(listOf(monday, sunday), result)
    }
}
