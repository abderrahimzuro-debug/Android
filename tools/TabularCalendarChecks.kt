import dz.oran.ilham.feature.home.TabularIslamicCalendar
import dz.oran.ilham.feature.home.TabularIslamicDate
import java.time.LocalDate
import java.util.Locale

private fun expect(date: String, year: Long, month: Int, day: Int) {
    val actual = TabularIslamicCalendar.from(LocalDate.parse(date))
    check(actual == TabularIslamicDate(year, month, day)) { "$date: expected $year-$month-$day but got $actual" }
}

fun main() {
    expect("2023-07-19", 1445, 1, 1)
    expect("2024-03-11", 1445, 9, 1)
    expect("2000-01-01", 1420, 9, 24)
    expect("0622-07-19", 1, 1, 1)
    expect("0622-07-18", 0, 12, 29)
    expect("2024-07-06", 1445, 12, 29)
    expect("2024-07-07", 1445, 12, 30)
    expect("2024-07-08", 1446, 1, 1)
    expect("2023-07-18", 1444, 12, 29)
    expect("2023-08-17", 1445, 1, 30)
    expect("2023-08-18", 1445, 2, 1)
    expect("2023-09-15", 1445, 2, 29)
    expect("2023-09-16", 1445, 3, 1)
    check(TabularIslamicCalendar.format(LocalDate.parse("2024-03-11"), Locale.forLanguageTag("en")) == "1 Ramadan 1445")
    check(TabularIslamicCalendar.format(LocalDate.parse("2024-03-11"), Locale.forLanguageTag("ar")) == "1 رمضان 1445")
    check(TabularIslamicCalendar.format(LocalDate.parse("2024-03-11"), Locale.forLanguageTag("ar-DZ")) == "1 رمضان 1445")

    val leapYears = setOf(2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29)
    var cycleDate = LocalDate.of(622, 7, 19)
    for (year in 1..30) {
        val leap = year in leapYears
        val length = if (leap) 355L else 354L
        check(TabularIslamicCalendar.from(cycleDate) == TabularIslamicDate(year.toLong(), 1, 1))
        check(TabularIslamicCalendar.from(cycleDate.plusDays(29)) == TabularIslamicDate(year.toLong(), 1, 30))
        check(TabularIslamicCalendar.from(cycleDate.plusDays(30)) == TabularIslamicDate(year.toLong(), 2, 1))
        check(TabularIslamicCalendar.from(cycleDate.plusDays(length - 1)) == TabularIslamicDate(year.toLong(), 12, if (leap) 30 else 29))
        cycleDate = cycleDate.plusDays(length)
    }
    check(cycleDate == LocalDate.of(622, 7, 19).plusDays(10631))
    check(TabularIslamicCalendar.from(cycleDate) == TabularIslamicDate(31, 1, 1))

    val start = LocalDate.of(1900, 1, 1)
    val end = LocalDate.of(2100, 12, 31)
    var date = start
    var previous = TabularIslamicCalendar.from(date)
    while (date < end) {
        date = date.plusDays(1)
        val current = TabularIslamicCalendar.from(date)
        check(current.month in 1..12 && current.day in 1..30) { "$date: $current" }
        val expected = if (current.year != previous.year) {
            current.year == previous.year + 1 && previous.month == 12 && current.month == 1 && current.day == 1
        } else if (current.month != previous.month) {
            current.month == previous.month + 1 && current.day == 1
        } else {
            current.day == previous.day + 1
        }
        check(expected) { "$date: $previous -> $current" }
        previous = current
    }
    println("Tabular calendar checks passed (4 reference dates, leap/month boundaries, Arabic/English and 1900–2100).")
}
