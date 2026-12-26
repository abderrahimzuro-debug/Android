package dz.oran.ilham.core.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AzkarRepository(private val assets: AssetReader) {
    private val mutex = Mutex()
    private val cache = mutableMapOf<String, List<AzkarItem>>()

    suspend fun items(language: String): List<AzkarItem> = mutex.withLock {
        val key = if (language == "en") "en" else "ar"
        cache[key] ?: assets.read<List<AzkarItem>>("azkar/$key.json").also { cache[key] = it }
    }
}
