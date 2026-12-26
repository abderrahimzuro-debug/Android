package dz.oran.ilham.core.data

import dz.oran.ilham.core.search.ArabicSearch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class HomeRepository(private val assets: AssetReader) {
    private val mutex = Mutex()
    private var items: List<HomeItem>? = null

    suspend fun items(): List<HomeItem> = mutex.withLock {
        items ?: assets.read<HomeIndex>("search/home_index_ar.json").items
            .filter { it.availablePhase == 1 }
            .also { items = it }
    }

    suspend fun search(query: String): List<HomeItem> {
        val normalized = ArabicSearch.normalize(query)
        val phaseOne = items()
        if (normalized.isEmpty()) return phaseOne
        return phaseOne.filter { item ->
            listOf(item.titleAr, item.titleEn, item.subtitleAr)
                .plus(item.keywordsAr).plus(item.keywordsEn)
                .any { ArabicSearch.normalize(it).contains(normalized) }
        }
    }
}
