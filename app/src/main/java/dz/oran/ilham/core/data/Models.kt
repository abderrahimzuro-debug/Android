package dz.oran.ilham.core.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class QuranAyah(
    val id: Int,
    val jozz: Int,
    @SerialName("sura_no") val surahNo: Int,
    @SerialName("sura_name_ar") val surahNameAr: String,
    @SerialName("sura_name_en") val surahNameEn: String,
    @Serializable(with = QuranPageSerializer::class) val page: QuranPage,
    @SerialName("line_start") val lineStart: Int,
    @SerialName("line_end") val lineEnd: Int,
    @SerialName("aya_no") val ayahNo: Int,
    @SerialName("aya_text") val text: String,
    @SerialName("aya_text_emlaey") val plainText: String? = null,
)

@Serializable
data class QuranPage(val start: Int, val end: Int, val raw: String) {
    val crossesPage: Boolean get() = start != end
}

object QuranPageSerializer : KSerializer<QuranPage> {
    override val descriptor = PrimitiveSerialDescriptor("QuranPage", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): QuranPage {
        val raw = (decoder as JsonDecoder).decodeJsonElement().jsonPrimitive.content
        val parts = raw.split('-', limit = 2)
        val start = parts.firstOrNull()?.toIntOrNull() ?: 0
        val end = parts.getOrNull(1)?.toIntOrNull() ?: start
        return QuranPage(start, end, raw)
    }

    override fun serialize(encoder: Encoder, value: QuranPage) {
        if (value.crossesPage) encoder.encodeString(value.raw) else encoder.encodeInt(value.start)
    }
}

data class Surah(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val ayahs: List<QuranAyah>,
) {
    val count: Int get() = ayahs.size
}

data class QuranCorpus(
    val ayahs: List<QuranAyah>,
    val surahs: List<Surah>,
    val normalized: Map<Int, String>,
    val pages: Map<Int, List<QuranAyah>>,
)

@Serializable
data class HadithBook(
    val collection: String,
    val file: String,
    val title: String,
    val count: Int,
)

@Serializable
data class HadithRecord(
    val id: Int,
    val book: String,
    val arabic: String,
    val reference: String,
    val grade: String,
)

data class HadithHit(
    val book: HadithBook,
    val record: HadithRecord?,
    val snippet: String,
)

@Serializable
data class AzkarItem(
    val order: Int,
    val content: String,
    val count: Int,
    @SerialName("count_description") val countDescription: String,
    val fadl: String,
    val source: String,
    val type: Int,
    val translation: String? = null,
    val transliteration: String? = null,
)

@Serializable
data class HomeIndex(
    val version: Int,
    val note: String,
    val items: List<HomeItem>,
)

@Serializable
data class HomeItem(
    val id: String,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("subtitle_ar") val subtitleAr: String,
    @SerialName("keywords_ar") val keywordsAr: List<String>,
    @SerialName("keywords_en") val keywordsEn: List<String>,
    val availablePhase: Int,
)
