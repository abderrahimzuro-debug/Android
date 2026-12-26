package dz.oran.ilham.core.data

import dz.oran.ilham.core.search.ArabicSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class QuranRepository(private val assets: AssetReader) {
    private val mutex = Mutex()
    private val cache = mutableMapOf<String, QuranCorpus>()

    suspend fun corpus(riwayah: String): QuranCorpus = mutex.withLock {
        cache[riwayah]?.let { return it }
        val file = if (riwayah == "warsh") "quran/warsh.json" else "quran/hafs_smart.json"
        val ayahs = assets.read<List<QuranAyah>>(file)
        val surahs = ayahs.groupBy { it.surahNo }.map { (number, records) ->
            val first = records.first()
            Surah(number, first.surahNameAr, first.surahNameEn, records)
        }.sortedBy { it.number }
        val normalized = ayahs.associate { ayah ->
            val text = if (riwayah == "warsh") ayah.text else ayah.plainText ?: ayah.text
            ayah.id to ArabicSearch.normalize(text)
        }
        val pages = ayahs.flatMap { ayah ->
            if (ayah.page.start <= 0 || ayah.page.end < ayah.page.start) emptyList()
            else (ayah.page.start..ayah.page.end).map { page -> page to ayah }
        }.groupBy({ it.first }, { it.second })
        QuranCorpus(ayahs, surahs, normalized, pages).also { cache[riwayah] = it }
    }

    suspend fun search(riwayah: String, query: String): List<QuranAyah> = withContext(Dispatchers.Default) {
        val normalized = ArabicSearch.normalize(query)
        if (normalized.isEmpty()) return@withContext emptyList()
        val corpus = corpus(riwayah)
        corpus.ayahs.filter { corpus.normalized[it.id]?.contains(normalized) == true }
    }
}
