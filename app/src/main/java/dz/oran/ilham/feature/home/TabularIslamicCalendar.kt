package dz.oran.ilham.feature.home

import java.time.LocalDate
import java.util.Locale

internal data class TabularIslamicDate(val year: Long, val month: Int, val day: Int)

internal object TabularIslamicCalendar {
    private const val GREGORIAN_EPOCH_JDN = 2440588L
    private const val ISLAMIC_EPOCH_JDN = 1948440L
    private const val CYCLE_DAYS = 10631L
    private val englishMonths = listOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula",
        "Jumada al-Akhirah", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah",
    )
    private val arabicMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    fun from(date: LocalDate): TabularIslamicDate {
        // Integer JDN for 1970-01-01 is 2440588; 1 Muharram 1 AH is 1948440.
        val days = date.toEpochDay() + GREGORIAN_EPOCH_JDN - ISLAMIC_EPOCH_JDN
        val quotient = days / CYCLE_DAYS
        // Floor division keeps the same leap cycle for dates before the epoch.
        val cycles = if (days % CYCLE_DAYS < 0) quotient - 1 else quotient
        var remaining = days - cycles * CYCLE_DAYS
        var yearInCycle = 1
        while (remaining >= daysInYear(yearInCycle)) {
            remaining -= daysInYear(yearInCycle)
            yearInCycle++
        }
        var month = 1
        while (remaining >= daysInMonth(month, yearInCycle)) {
            remaining -= daysInMonth(month, yearInCycle)
            month++
        }
        return TabularIslamicDate(cycles * 30 + yearInCycle, month, remaining.toInt() + 1)
    }

    fun format(date: LocalDate, locale: Locale): String {
        val islamic = from(date)
        val months = if (locale.language == "ar") arabicMonths else englishMonths
        return "${islamic.day} ${months[islamic.month - 1]} ${islamic.year}"
    }

    private fun isLeap(yearInCycle: Int): Boolean = when (yearInCycle) {
        2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29 -> true
        else -> false
    }

    private fun daysInYear(yearInCycle: Int): Int = if (isLeap(yearInCycle)) 355 else 354

    private fun daysInMonth(month: Int, yearInCycle: Int): Int = when {
        month == 12 -> if (isLeap(yearInCycle)) 30 else 29
        month % 2 == 1 -> 30
        else -> 29
    }
}
