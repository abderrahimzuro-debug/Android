package dz.oran.ilham.core.data

object QuranPagination {
    const val FIRST_PAGE = 1
    const val LAST_PAGE = 604

    fun isPage(page: Int): Boolean = page in FIRST_PAGE..LAST_PAGE

    fun clamp(page: Int): Int = page.coerceIn(FIRST_PAGE, LAST_PAGE)

    fun step(page: Int, delta: Int): Int = clamp(page + delta)

    fun pages(start: Int, end: Int): IntRange? =
        if (start in FIRST_PAGE..LAST_PAGE && end in start..LAST_PAGE) start..end else null

    fun parsePage(value: String): Int? {
        val text = value.trim()
        if (text.isEmpty()) return null
        var result = 0
        for (char in text) {
            val digit = when (char) {
                in '0'..'9' -> char - '0'
                in '\u0660'..'\u0669' -> char - '\u0660'
                in '\u06F0'..'\u06F9' -> char - '\u06F0'
                else -> return null
            }
            if (result > (Int.MAX_VALUE - digit) / 10) return null
            result = result * 10 + digit
        }
        return result.takeIf(::isPage)
    }
}
