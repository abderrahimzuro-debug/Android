package dz.oran.ilham.core.search

object ArabicSearch {
    fun normalize(input: String): String = normalizedWithOffsets(input).first

    fun find(text: String, query: String): Int? {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return null
        val (normalized, offsets) = normalizedWithOffsets(text)
        val match = normalized.indexOf(normalizedQuery)
        return if (match < 0) null else offsets.getOrNull(match)
    }

    private fun normalizedWithOffsets(input: String): Pair<String, List<Int>> {
        val offsets = ArrayList<Int>()
        val text = buildString {
            var pendingSpace: Int? = null
            input.forEachIndexed { index, original ->
                val char = normalizedChar(original) ?: return@forEachIndexed
                if (char.isWhitespace()) {
                    if (pendingSpace == null) pendingSpace = index
                } else {
                    if (isNotEmpty() && pendingSpace != null) {
                        append(' ')
                        offsets.add(pendingSpace!!)
                    }
                    pendingSpace = null
                    append(char.lowercaseChar())
                    offsets.add(index)
                }
            }
        }
        return text to offsets
    }

    fun snippet(text: String, query: String, radius: Int = 80): String {
        val match = find(text, query) ?: 0
        val start = (match - radius).coerceAtLeast(0)
        val end = (match + query.length + radius).coerceAtMost(text.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < text.length) "…" else ""
        return prefix + text.substring(start, end).trim() + suffix
    }

    private fun normalizedChar(char: Char): Char? = when (char) {
        '\u0640', '\u0670' -> null
        in '\u064B'..'\u0652' -> null
        'أ', 'إ', 'آ', 'ٱ' -> 'ا'
        'ؤ' -> 'و'
        'ئ', 'ى' -> 'ي'
        'ة' -> 'ه'
        else -> char
    }
}
