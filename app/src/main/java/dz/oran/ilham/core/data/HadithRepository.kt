package dz.oran.ilham.core.data

import dz.oran.ilham.core.search.ArabicSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

class HadithRepository(private val assets: AssetReader) {
    private val indexMutex = Mutex()
    private val bookMutex = Mutex()
    private var index: List<HadithBook>? = null
    private val books = mutableMapOf<String, List<HadithRecord>>()

    suspend fun index(): List<HadithBook> = indexMutex.withLock {
        index ?: assets.read<List<HadithBook>>("hadith/index.json").also { index = it }
    }

    suspend fun book(file: String): List<HadithRecord> = bookMutex.withLock {
        books[file]?.let { return it }
        val safeFile = index().firstOrNull { it.file == file }?.file
            ?: error("Unknown hadith book: $file")
        assets.read<List<HadithRecord>>("hadith/$safeFile").also { books[file] = it }
    }

    suspend fun search(query: String, onProgress: (List<HadithHit>) -> Unit = {}): List<HadithHit> = withContext(Dispatchers.Default) {
        val normalized = ArabicSearch.normalize(query)
        if (normalized.isEmpty()) return@withContext emptyList()
        val results = mutableListOf<HadithHit>()
        for (book in index()) {
            val previousSize = results.size
            currentCoroutineContext().ensureActive()
            if (ArabicSearch.normalize(book.title).contains(normalized)) {
                results += HadithHit(book, null, book.title)
            }
            val records = bookMutex.withLock { books[book.file] } ?: assets.read<List<HadithRecord>>("hadith/${book.file}")
            for (record in records) {
                currentCoroutineContext().ensureActive()
                val textMatch = ArabicSearch.find(record.arabic, query)
                val referenceMatch = ArabicSearch.normalize(record.reference).contains(normalized)
                val gradeMatch = ArabicSearch.normalize(record.grade).contains(normalized)
                if (textMatch != null || referenceMatch || gradeMatch) {
                    val snippet = when {
                        textMatch != null -> ArabicSearch.snippet(record.arabic, query)
                        referenceMatch -> record.reference
                        else -> record.grade
                    }
                    results += HadithHit(book, record, snippet)
                }
            }
            if (results.size != previousSize) onProgress(results.toList())
            yield()
        }
        results
    }
}
