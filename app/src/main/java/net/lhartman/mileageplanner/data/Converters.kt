package net.lhartman.mileageplanner.data

import androidx.room.TypeConverter
import java.math.BigDecimal
import java.time.LocalDate

private const val TENTHS_PER_UNIT = 10

class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): LocalDate? {
        return value?.let { LocalDate.ofEpochDay(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: LocalDate?): Long? {
        return date?.toEpochDay()
    }

    @TypeConverter
    fun mileageFromInt(value: Int?): BigDecimal? {
        return value?.let {
            if (it % TENTHS_PER_UNIT == 0) {
                BigDecimal.valueOf((it / TENTHS_PER_UNIT).toLong())
            } else {
                BigDecimal.valueOf(it.toLong(), 1)
            }
        }
    }

    @TypeConverter
    fun intFromMileage(mileage: BigDecimal?): Int? {
        return mileage?.let { (it * BigDecimal.TEN).toInt() }
    }
}
