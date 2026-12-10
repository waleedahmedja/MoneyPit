package com.waleedahmedja.moneypit.data.db

import androidx.room.TypeConverter
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

/**
 * How non-primitive types are stored in SQLite:
 *  - BigDecimal -> plain decimal text ("1234.50"). Exact, no floating point.
 *  - LocalDate  -> ISO text ("2026-11-05"). A calendar date with no timezone, and sorts correctly as text.
 *  - YearMonth  -> ISO text ("2026-11").
 */
class Converters {
    @TypeConverter
    fun bigDecimalToString(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun stringToBigDecimal(value: String?): BigDecimal? = value?.let { BigDecimal(it) }

    @TypeConverter
    fun localDateToString(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    @TypeConverter
    fun yearMonthToString(value: YearMonth?): String? = value?.toString()

    @TypeConverter
    fun stringToYearMonth(value: String?): YearMonth? = value?.let { YearMonth.parse(it) }
}
