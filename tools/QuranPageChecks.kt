import dz.oran.ilham.core.data.QuranPagination

fun main() {
    check(QuranPagination.FIRST_PAGE == 1 && QuranPagination.LAST_PAGE == 604)
    check((1..604).all(QuranPagination::isPage))
    check(!QuranPagination.isPage(0) && !QuranPagination.isPage(605))
    check(QuranPagination.clamp(-10) == 1 && QuranPagination.clamp(900) == 604)
    check(QuranPagination.step(1, -1) == 1 && QuranPagination.step(604, 1) == 604)
    check(QuranPagination.step(85, 1) == 86 && QuranPagination.step(86, -1) == 85)
    val special = mapOf(536 to (85 to 86), 2434 to (317 to 318), 2824 to (354 to 355), 2830 to (355 to 356))
    special.forEach { (_, range) -> check(QuranPagination.pages(range.first, range.second)?.toList() == listOf(range.first, range.second)) }
    check(QuranPagination.pages(1, 1)?.toList() == listOf(1))
    check(QuranPagination.pages(604, 604)?.toList() == listOf(604))
    check(QuranPagination.pages(86, 85) == null && QuranPagination.pages(0, 1) == null && QuranPagination.pages(604, 605) == null)
    check(QuranPagination.parsePage("1") == 1 && QuranPagination.parsePage(" 604 ") == 604)
    check(QuranPagination.parsePage("٨٥") == 85 && QuranPagination.parsePage("۳۱۷") == 317)
    check(QuranPagination.parsePage("0") == null && QuranPagination.parsePage("605") == null && QuranPagination.parsePage("85-86") == null)
    check(QuranPagination.parsePage("99999999999999999999") == null && QuranPagination.parsePage("") == null)
    println("PASS: Qur'an page bounds, navigation, four Warsh ranges, and localized numeric jumps")
}
