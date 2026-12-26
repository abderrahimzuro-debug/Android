package dz.oran.ilham.core.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

class AssetReader(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend inline fun <reified T> read(path: String): T = read(path, serializer<T>())

    @PublishedApi
    internal suspend fun <T> read(path: String, serializer: KSerializer<T>): T = withContext(Dispatchers.IO) {
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { reader ->
            json.decodeFromString(serializer, reader.readText())
        }
    }
}
