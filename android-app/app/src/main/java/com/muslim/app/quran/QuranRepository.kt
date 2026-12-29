package com.muslim.app.quran

import android.content.Context
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

data class Surah(
    val number: Int,
    val name: String,
    val ayahCount: Int,
    val revelationType: String
)

data class Ayah(val surahNumber: Int, val number: Int, val text: String) {
    val key: String get() = "$surahNumber:$number"
}

data class QuranMarker(val index: Int, val surahNumber: Int, val ayahNumber: Int)

data class QuranMetadata(
    val juzStarts: List<QuranMarker>,
    val hizbQuarterStarts: List<QuranMarker>,
    val pageStarts: List<QuranMarker>
) {
    fun markerAt(markers: List<QuranMarker>, surah: Int, ayah: Int): QuranMarker? =
        markers.lastOrNull {
            it.surahNumber < surah || (it.surahNumber == surah && it.ayahNumber <= ayah)
        }

    fun locationAt(surah: Int, ayah: Int): QuranLocation = QuranLocation(
        juz = markerAt(juzStarts, surah, ayah)?.index,
        hizbQuarter = markerAt(hizbQuarterStarts, surah, ayah)?.index,
        page = markerAt(pageStarts, surah, ayah)?.index
    )

    fun startOf(kind: QuranMarkerKind, index: Int): QuranMarker? = when (kind) {
        QuranMarkerKind.Juz -> juzStarts.firstOrNull { it.index == index }
        QuranMarkerKind.Hizb -> hizbQuarterStarts.firstOrNull { (it.index + 3) / 4 == index }
        QuranMarkerKind.Page -> pageStarts.firstOrNull { it.index == index }
    }

    fun count(kind: QuranMarkerKind): Int = when (kind) {
        QuranMarkerKind.Juz -> juzStarts.size
        QuranMarkerKind.Hizb -> (hizbQuarterStarts.lastOrNull()?.index ?: 0) / 4
        QuranMarkerKind.Page -> pageStarts.size
    }
}

data class QuranLocation(val juz: Int?, val hizbQuarter: Int?, val page: Int?) {
    val hizb: Int? get() = hizbQuarter?.let { (it + 3) / 4 }
}

enum class QuranMarkerKind(val label: String) {
    Page("صفحة"),
    Juz("جزء"),
    Hizb("حزب")
}

data class QuranData(
    val surahs: List<Surah>,
    val ayahs: List<Ayah>,
    val metadata: QuranMetadata
) {
    fun ayahsIn(surahNumber: Int): List<Ayah> = ayahs.filter { it.surahNumber == surahNumber }

    fun surah(number: Int): Surah? = surahs.getOrNull(number - 1)?.takeIf { it.number == number }

    fun ayahCount(surahNumber: Int): Int = surah(surahNumber)?.ayahCount ?: 0
}

class QuranRepository(private val context: Context) {
    suspend fun load(): QuranData = withContext(Dispatchers.IO) {
        val ayahs = context.assets.open("quran-uthmani.txt")
            .bufferedReader(Charsets.UTF_8)
            .useLines { lines ->
                lines.mapNotNull { line ->
                    if (line.isBlank() || line.startsWith("#")) return@mapNotNull null
                    val fields = line.split('|', limit = 3)
                    if (fields.size != 3) return@mapNotNull null
                    val surahNumber = fields[0].toIntOrNull() ?: return@mapNotNull null
                    val ayahNumber = fields[1].toIntOrNull() ?: return@mapNotNull null
                    Ayah(surahNumber, ayahNumber, fields[2])
                }.toList()
            }
        val metadata = context.assets.open("quran-data.xml").bufferedReader(Charsets.UTF_8).use { reader ->
            val parser = Xml.newPullParser()
            parser.setInput(reader)
            val surahs = mutableListOf<Surah>()
            val juzStarts = mutableListOf<QuranMarker>()
            val hizbStarts = mutableListOf<QuranMarker>()
            val pageStarts = mutableListOf<QuranMarker>()
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType != XmlPullParser.START_TAG) continue
                val tag = parser.name
                val index = parser.getAttributeValue(null, "index")?.toIntOrNull() ?: continue
                when (tag) {
                    "sura" -> {
                        val name = parser.getAttributeValue(null, "name") ?: continue
                        val ayahCount = parser.getAttributeValue(null, "ayas")?.toIntOrNull() ?: continue
                        val revelationType = parser.getAttributeValue(null, "type").orEmpty()
                        surahs += Surah(index, name, ayahCount, revelationType)
                    }
                    "juz" -> marker(parser, index)?.let(juzStarts::add)
                    "quarter" -> marker(parser, index)?.let(hizbStarts::add)
                    "page" -> marker(parser, index)?.let(pageStarts::add)
                }
            }
            QuranMetadata(surahs, juzStarts, hizbStarts, pageStarts)
        }
        QuranData(metadata.surahs, ayahs, metadata)
    }

    private companion object {
        fun marker(parser: XmlPullParser, index: Int): QuranMarker? {
            val surah = parser.getAttributeValue(null, "sura")?.toIntOrNull() ?: return null
            val ayah = parser.getAttributeValue(null, "aya")?.toIntOrNull() ?: return null
            return QuranMarker(index, surah, ayah)
        }
    }
}
