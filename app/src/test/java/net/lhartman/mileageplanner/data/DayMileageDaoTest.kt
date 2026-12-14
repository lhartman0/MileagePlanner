package net.lhartman.mileageplanner.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class DayMileageDaoTest {

    private lateinit var database: MileageDatabase
    private lateinit var dao: DayMileageDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, MileageDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.dayMileageDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndGetAllDays_returnsOrderedByDayAndPreservesTenths() = runTest {
        val wednesday = DayMileage(LocalDate.of(2024, 7, 17), BigDecimal("6.5"))
        val monday = DayMileage(LocalDate.of(2024, 7, 15), BigDecimal("4"))
        val tuesday = DayMileage(LocalDate.of(2024, 7, 16), BigDecimal("10"))

        dao.insert(wednesday, monday, tuesday)

        assertEquals(listOf(monday, tuesday, wednesday), dao.getAllDays().first())
    }

    @Test
    fun insertDuplicateDay_replacesExistingRow() = runTest {
        val date = LocalDate.of(2024, 7, 15)
        dao.insert(DayMileage(date, BigDecimal("3")))
        dao.insert(DayMileage(date, BigDecimal("8.5")))

        assertEquals(DayMileage(date, BigDecimal("8.5")), dao.getDayMileage(date).first())
    }

    @Test
    fun updateAndDelete_modifiesAndRemovesRow() = runTest {
        val monday = DayMileage(LocalDate.of(2024, 7, 15), BigDecimal("5"))
        val tuesday = DayMileage(LocalDate.of(2024, 7, 16), BigDecimal("2"))
        dao.insert(monday, tuesday)

        val updatedMonday = DayMileage(monday.day, BigDecimal("12"))
        dao.update(updatedMonday)
        assertEquals(updatedMonday, dao.getDayMileage(monday.day).first())

        dao.delete(tuesday)
        assertEquals(listOf(updatedMonday), dao.getAllDays().first())
    }

    @Test
    fun getWeekMileage_returnsInclusiveRangeOnly() = runTest {
        val beforeWeek = DayMileage(LocalDate.of(2024, 7, 14), BigDecimal("3"))
        val startOfWeek = DayMileage(LocalDate.of(2024, 7, 15), BigDecimal("5"))
        val midWeek = DayMileage(LocalDate.of(2024, 7, 18), BigDecimal("7.5"))
        val endOfWeek = DayMileage(LocalDate.of(2024, 7, 21), BigDecimal("10"))
        val afterWeek = DayMileage(LocalDate.of(2024, 7, 22), BigDecimal("4"))
        dao.insert(beforeWeek, startOfWeek, midWeek, endOfWeek, afterWeek)

        val result = dao.getWeekMileage(
            startOfWeek = LocalDate.of(2024, 7, 15),
            endOfWeek = LocalDate.of(2024, 7, 21),
        ).first()

        assertEquals(listOf(startOfWeek, midWeek, endOfWeek), result)
    }
}
