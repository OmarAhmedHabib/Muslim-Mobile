package com.muslim.app.quran.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import com.muslim.app.data.AppPreferences
import com.muslim.app.quran.Ayah
import com.muslim.app.quran.QuranData
import com.muslim.app.quran.QuranMarkerKind
import com.muslim.app.quran.Surah

private const val TANZIL_URL = "https://tanzil.net/"

@Composable
fun QuranScreen(
    data: QuranData?,
    loadError: String?,
    preferences: AppPreferences,
    onSavePosition: (Int, Int) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onChangeFontSize: (Int) -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var openedSurah by rememberSaveable { mutableIntStateOf(0) }
    var showBookmarks by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    BackHandler(enabled = openedSurah != 0) { openedSurah = 0 }

    if (data == null) {
        Column(modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
            if (loadError == null) {
                Text("جارٍ تحميل المصحف من التخزين المحلي…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("تعذر تحميل بيانات القرآن من التخزين المحلي.", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(loadError, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onRetryLoad) { Text("إعادة المحاولة") }
            }
        }
        return
    }

    val surah = data.surah(openedSurah)
    if (surah == null) {
        Column(modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "نصّ عثماني محلي موثّق",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = { showBookmarks = !showBookmarks }) {
                    Text(if (showBookmarks) "فهرس السور" else "المحفوظات (${arabicDigits(preferences.quranBookmarks.size)})")
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; showBookmarks = false },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                placeholder = { Text("ابحث باسم السورة أو في نص الآيات") },
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(6.dp))
            SourceLinkLine()
            if (preferences.lastReadSurah in 1..114) {
                val lastSurah = data.surah(preferences.lastReadSurah)
                TextButton(
                    onClick = {
                        openedSurah = preferences.lastReadSurah
                        showBookmarks = false
                    }
                ) {
                    Text("متابعة القراءة: ${lastSurah?.name} · آية ${arabicDigits(preferences.lastReadAyah)}")
                }
            }
            val normalizedQuery = normalizeArabicSearch(query.trim())
            val requestedSurah = parseNumber(query.trim())
            val matchingSurahs = if (normalizedQuery.isEmpty() || showBookmarks) emptyList() else {
                data.surahs.filter {
                    normalizeArabicSearch(it.name).contains(normalizedQuery) ||
                        it.number == requestedSurah
                }
            }
            val matchingAyahs = if (normalizedQuery.isEmpty() || showBookmarks) emptyList() else {
                data.ayahs.asSequence()
                    .filter { normalizeArabicSearch(it.text).contains(normalizedQuery) }
                    .take(100)
                    .toList()
            }
            val bookmarkedAyahs = if (showBookmarks) {
                preferences.quranBookmarks.mapNotNull { key ->
                    data.ayahs.firstOrNull { it.key == key }
                }
            } else emptyList()

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (showBookmarks) {
                    item { SectionTitle("الآيات المحفوظة") }
                    if (bookmarkedAyahs.isEmpty()) {
                        item { InfoText("لم تحفظ آيات بعد. افتح سورة واضغط «حفظ» بجوار الآية.") }
                    } else {
                        items(bookmarkedAyahs, key = { "bookmark-${it.key}" }) { ayah ->
                            AyahSearchResult(ayah, data, onClick = {
                                openedSurah = ayah.surahNumber
                                showBookmarks = false
                                onSavePosition(ayah.surahNumber, ayah.number)
                            })
                        }
                    }
                } else if (normalizedQuery.isEmpty()) {
                    item { SectionTitle("السور · ${arabicDigits(data.surahs.size)}") }
                    items(data.surahs, key = { "surah-${it.number}" }) { item ->
                        SurahRow(item) {
                            openedSurah = item.number
                            onSavePosition(item.number, 1)
                        }
                    }
                } else {
                    item { SectionTitle("السور المطابقة · ${arabicDigits(matchingSurahs.size)}") }
                    if (matchingSurahs.isEmpty()) item { InfoText("لا توجد سورة مطابقة.") }
                    items(matchingSurahs, key = { "search-surah-${it.number}" }) { item ->
                        SurahRow(item) {
                            openedSurah = item.number
                            onSavePosition(item.number, 1)
                        }
                    }
                    item { SectionTitle("الآيات المطابقة · ${if (matchingAyahs.size == 100) "١٠٠+" else arabicDigits(matchingAyahs.size)}") }
                    if (matchingAyahs.isEmpty()) item { InfoText("لا توجد آيات مطابقة لهذا البحث.") }
                    items(matchingAyahs, key = { "search-ayah-${it.key}" }) { ayah ->
                        AyahSearchResult(ayah, data, onClick = {
                            openedSurah = ayah.surahNumber
                            onSavePosition(ayah.surahNumber, ayah.number)
                        })
                    }
                }
                item { SourceNotice() }
            }
        }
    } else {
        val ayahs = remember(data, surah.number) { data.ayahsIn(surah.number) }
        var targetVerse by rememberSaveable(surah.number) {
            mutableStateOf(preferences.lastReadAyah.toString())
        }
        var targetMarker by rememberSaveable { mutableStateOf(QuranMarkerKind.Page.name) }
        var targetMarkerIndex by rememberSaveable { mutableStateOf("") }
        var markerMenuExpanded by rememberSaveable { mutableStateOf(false) }
        val markerKind = QuranMarkerKind.valueOf(targetMarker)
        val location = data.metadata.locationAt(surah.number, preferences.lastReadAyah)
        LaunchedEffect(surah.number, preferences.lastReadAyah) {
            targetVerse = preferences.lastReadAyah.toString()
            val index = ayahs.indexOfFirst { it.number == preferences.lastReadAyah }
            if (index >= 0) listState.scrollToItem(index)
        }
        LaunchedEffect(surah.number, ayahs) {
            androidx.compose.runtime.snapshotFlow { listState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .collectLatest { itemIndex ->
                    delay(600)
                    ayahs.getOrNull(itemIndex)?.let { onSavePosition(surah.number, it.number) }
                }
        }
        Column(modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { openedSurah = 0 }) { Text("‹ الفهرس") }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(surah.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("سورة ${arabicDigits(surah.number)} · ${arabicDigits(ayahs.size)} آية", style = MaterialTheme.typography.labelSmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onChangeFontSize(preferences.quranFontSize - 2) }) { Text("−") }
                    Text("${arabicDigits(preferences.quranFontSize)}", style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = { onChangeFontSize(preferences.quranFontSize + 2) }) { Text("+") }
                }
            }
            SourceLinkLine()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = targetVerse,
                    onValueChange = { targetVerse = it.filter(Char::isDigit).take(3) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("رقم الآية") }
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    val verse = parseNumber(targetVerse)?.coerceIn(1, ayahs.size) ?: 1
                    targetVerse = verse.toString()
                    onSavePosition(surah.number, verse)
                }) { Text("انتقال") }
            }
            Text(
                "الجزء ${location.juz?.let(::arabicDigits) ?: "—"} · " +
                    "الحزب ${location.hizb?.let(::arabicDigits) ?: "—"} · " +
                    "الصفحة ${location.page?.let(::arabicDigits) ?: "—"}",
                modifier = Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 2.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.layout.Box {
                    OutlinedButton(onClick = { markerMenuExpanded = true }) {
                        Text(markerKind.label)
                    }
                    DropdownMenu(
                        expanded = markerMenuExpanded,
                        onDismissRequest = { markerMenuExpanded = false }
                    ) {
                        QuranMarkerKind.entries.forEach { kind ->
                            DropdownMenuItem(
                                text = { Text(kind.label) },
                                onClick = {
                                    targetMarker = kind.name
                                    targetMarkerIndex = ""
                                    markerMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                OutlinedTextField(
                    value = targetMarkerIndex,
                    onValueChange = { targetMarkerIndex = it.filter(Char::isDigit).take(3) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("رقم ${markerKind.label}") }
                )
                Spacer(Modifier.width(6.dp))
                Button(onClick = {
                    val index = parseNumber(targetMarkerIndex)
                    val marker = index?.takeIf { it in 1..data.metadata.count(markerKind) }
                        ?.let { data.metadata.startOf(markerKind, it) }
                    if (marker != null) {
                        openedSurah = marker.surahNumber
                        onSavePosition(marker.surahNumber, marker.ayahNumber)
                    }
                }) { Text("اذهب") }
            }
            Spacer(Modifier.height(4.dp))
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(ayahs, key = { _, ayah -> "reader-${ayah.key}" }) { _, ayah ->
                    AyahReaderCard(
                        ayah = ayah,
                        fontSize = preferences.quranFontSize,
                        isBookmarked = ayah.key in preferences.quranBookmarks,
                        onBookmark = { onToggleBookmark(ayah.key) },
                        onRead = { onSavePosition(surah.number, ayah.number) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceLinkLine() {
    val uriHandler = LocalUriHandler.current
    TextButton(
        onClick = { uriHandler.openUri(TANZIL_URL) },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
    ) {
        Text("Tanzil Project · CC BY 3.0 · $TANZIL_URL", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SurahRow(surah: Surah, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                arabicDigits(surah.number),
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.width(13.dp))
            Text(surah.name, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("‹", fontSize = 24.sp, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun AyahSearchResult(ayah: Ayah, data: QuranData, onClick: () -> Unit) {
    val name = data.surah(ayah.surahNumber)?.name.orEmpty()
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(13.dp)) {
            Text("$name · آية ${arabicDigits(ayah.number)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(5.dp))
            Text(ayah.text, textAlign = TextAlign.Right, fontSize = 20.sp, lineHeight = 34.sp)
        }
    }
}

@Composable
private fun AyahReaderCard(
    ayah: Ayah,
    fontSize: Int,
    isBookmarked: Boolean,
    onBookmark: () -> Unit,
    onRead: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("آية ${arabicDigits(ayah.number)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                TextButton(onClick = onBookmark) {
                    Text(if (isBookmarked) "إزالة الحفظ" else "حفظ")
                }
            }
            Text(
                text = ayah.text,
                modifier = Modifier.fillMaxWidth().clickable { onRead() }.padding(vertical = 3.dp),
                textAlign = TextAlign.Right,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.65f).sp
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun InfoText(text: String) {
    Text(text, modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SourceNotice() {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp)
    ) {
        Text(
            "نص القرآن: Tanzil Project · Uthmani 1.1",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        TextButton(
            onClick = { uriHandler.openUri(TANZIL_URL) },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            Text(TANZIL_URL, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            "Copyright (C) 2007-2026 Tanzil Project · CC BY 3.0. " +
                "Metadata: Copyright (C) 2008-2009 Tanzil.info · License: cc-by. " +
                "النص منقول حرفيًا دون تعديل.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
            onClick = { uriHandler.openUri("https://tanzil.net/docs/Quran_Metadata") },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            Text("Tanzil Quran Metadata documentation", style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun normalizeArabicSearch(value: String): String = value
    .lowercase()
    .replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u08D3-\\u08FF\\u0640]"), "")
    .replace(Regex("[أإآٱ]"), "ا")
    .replace('ى', 'ي')

private fun arabicDigits(number: Int): String = number.toString().map { digit ->
    if (digit in '0'..'9') ('٠'.code + (digit - '0')).toChar() else digit
}.joinToString("")

private fun parseNumber(value: String): Int? {
    val asciiDigits = value.mapNotNull { character ->
        character.digitToIntOrNull()?.let { ('0'.code + it).toChar() }
    }.joinToString("")
    return asciiDigits.toIntOrNull()
}
