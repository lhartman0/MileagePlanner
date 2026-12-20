package net.lhartman.mileageplanner.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import net.lhartman.mileageplanner.data.DayMileage
import net.lhartman.mileageplanner.data.MileageRepository
import net.lhartman.mileageplanner.data.SettingsRepository
import net.lhartman.mileageplanner.utils.getWeek
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.annotation.AnnotationTarget.CLASS

class MileageViewModelImpl(
    private val repository: MileageRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel(), MileageViewModel {

    private val _copiedWeekMutableStateFlow = MutableStateFlow(emptyList<DayMileage>())
    override val copiedWeekStateFlow: StateFlow<List<DayMileage>> =
        _copiedWeekMutableStateFlow.asStateFlow()

    override val showWeeklyChangeVisualization: StateFlow<Boolean> =
        settingsRepository.showWeeklyChangeVisualization

    override fun setShowWeeklyChangeVisualization(enabled: Boolean) {
        settingsRepository.setShowWeeklyChangeVisualization(enabled)
    }

    override fun copyWeek(week: List<DayMileage>) {
        _copiedWeekMutableStateFlow.value = week
    }

    @Suppress("SpreadOperator")
    override fun pasteWeek(week: List<LocalDate>) {
        val copiedWeek = copiedWeekStateFlow.value
        val newWeek = week.map { day ->
            val match = copiedWeek.firstOrNull { it.day.dayOfWeek == day.dayOfWeek }
            val newMileage = if (match == null) BigDecimal.ZERO else match.mileage
            DayMileage(day, newMileage)
        }
        updateMileage(*newWeek.toTypedArray())
    }

    override fun clearCopiedWeek() {
        _copiedWeekMutableStateFlow.value = emptyList()
    }

    override fun getAllMileageValues(): Flow<List<DayMileage>> = repository.getAllStream()

    override fun getMileageValues(date: LocalDate): Flow<List<DayMileage>> {
        return repository.getWeekMileage(date).transform { mileageList ->
            val mutableMileageList = mileageList.toMutableList()
            val week = date.getWeek()
            for (day in week) {
                if (mutableMileageList.none { it.day == day }) {
                    mutableMileageList.add(day.dayOfWeek.ordinal, DayMileage(day, BigDecimal.ZERO))
                }
            }
            emit(mutableMileageList)
        }
    }

    override fun updateMileage(vararg dayMileage: DayMileage) {
        viewModelScope.launch {
            repository.insertDayMileage(*dayMileage)
        }
    }
}

@PreviewOnly
class MileageViewModelPreviewImpl : MileageViewModel {
    override val copiedWeekStateFlow: StateFlow<List<DayMileage>> =
        MutableStateFlow(emptyList<DayMileage>()).asStateFlow()

    override val showWeeklyChangeVisualization: StateFlow<Boolean> =
        MutableStateFlow(true).asStateFlow()

    override fun setShowWeeklyChangeVisualization(enabled: Boolean) = Unit

    override fun copyWeek(week: List<DayMileage>) = Unit

    override fun pasteWeek(week: List<LocalDate>) = Unit

    override fun clearCopiedWeek() = Unit

    override fun getAllMileageValues(): Flow<List<DayMileage>> = flowOf(MileageViewModel.INITIAL)

    override fun getMileageValues(date: LocalDate): Flow<List<DayMileage>> =
        flowOf(MileageViewModel.INITIAL)

    override fun updateMileage(vararg dayMileage: DayMileage) = Unit
}

interface MileageViewModel {

    val copiedWeekStateFlow: StateFlow<List<DayMileage>>

    val showWeeklyChangeVisualization: StateFlow<Boolean>

    fun setShowWeeklyChangeVisualization(enabled: Boolean)

    fun copyWeek(week: List<DayMileage>)

    fun pasteWeek(week: List<LocalDate>)

    fun clearCopiedWeek()

    fun getAllMileageValues(): Flow<List<DayMileage>>

    fun getMileageValues(date: LocalDate): Flow<List<DayMileage>>

    fun updateMileage(vararg dayMileage: DayMileage)

    companion object {
        val INITIAL get() = LocalDate.now().getWeek().map { DayMileage(it, BigDecimal.ZERO) }
    }
}

@RequiresOptIn(message = "This is to be used in Compose functions that are for Preview only.")
@Retention(AnnotationRetention.BINARY)
@Target(CLASS)
annotation class PreviewOnly
