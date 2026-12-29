package com.muslim.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "muslim_settings"
)

data class AppPreferences(
    val dhikrCount: Int = 0,
    val dhikrTarget: Int = 33,
    val completedJuz: Int = 0,
    val theme: String = "system",
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val quranBookmarks: Set<String> = emptySet(),
    val quranFontSize: Int = 28,
    val prayerLocationName: String? = null,
    val prayerLatitude: Double? = null,
    val prayerLongitude: Double? = null,
    val prayerTimeZone: String? = null,
    val prayerCalculationMethod: String = "MUSLIM_WORLD_LEAGUE",
    val prayerMadhab: String = "SHAFI",
    val fajrAdjustment: Int = 0,
    val sunriseAdjustment: Int = 0,
    val dhuhrAdjustment: Int = 0,
    val asrAdjustment: Int = 0,
    val maghribAdjustment: Int = 0,
    val ishaAdjustment: Int = 0
)

class AppPreferencesRepository(context: Context) {
    private val store = context.settingsStore

    val preferences: Flow<AppPreferences> = store.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { values ->
            AppPreferences(
                dhikrCount = values[DhikrCount] ?: 0,
                dhikrTarget = values[DhikrTarget] ?: 33,
                completedJuz = values[CompletedJuz] ?: 0,
                theme = values[Theme] ?: "system",
                lastReadSurah = (values[LastReadSurah] ?: 1).coerceIn(1, 114),
                lastReadAyah = (values[LastReadAyah] ?: 1).coerceAtLeast(1),
                quranBookmarks = values[QuranBookmarks].orEmpty()
                    .split(',')
                    .filter { it.matches(Regex("\\d{1,3}:\\d{1,3}")) }
                    .toSet(),
                quranFontSize = (values[QuranFontSize] ?: 28).coerceIn(20, 40),
                prayerLocationName = values[PrayerLocationName],
                prayerLatitude = values[PrayerLatitude],
                prayerLongitude = values[PrayerLongitude],
                prayerTimeZone = values[PrayerTimeZone],
                prayerCalculationMethod = values[PrayerCalculationMethod] ?: "MUSLIM_WORLD_LEAGUE",
                prayerMadhab = values[PrayerMadhab] ?: "SHAFI",
                fajrAdjustment = (values[FajrAdjustment] ?: 0).coerceIn(-30, 30),
                sunriseAdjustment = (values[SunriseAdjustment] ?: 0).coerceIn(-30, 30),
                dhuhrAdjustment = (values[DhuhrAdjustment] ?: 0).coerceIn(-30, 30),
                asrAdjustment = (values[AsrAdjustment] ?: 0).coerceIn(-30, 30),
                maghribAdjustment = (values[MaghribAdjustment] ?: 0).coerceIn(-30, 30),
                ishaAdjustment = (values[IshaAdjustment] ?: 0).coerceIn(-30, 30)
            )
        }

    suspend fun savePrayerLocation(name: String, latitude: Double, longitude: Double, timeZone: String) {
        store.edit {
            it[PrayerLocationName] = name
            it[PrayerLatitude] = latitude
            it[PrayerLongitude] = longitude
            it[PrayerTimeZone] = timeZone
        }
    }

    suspend fun savePrayerCalculation(method: String, madhab: String) {
        store.edit {
            it[PrayerCalculationMethod] = method
            it[PrayerMadhab] = madhab
        }
    }

    suspend fun savePrayerAdjustment(prayer: String, minutes: Int) {
        val key = when (prayer) {
            "fajr" -> FajrAdjustment
            "sunrise" -> SunriseAdjustment
            "dhuhr" -> DhuhrAdjustment
            "asr" -> AsrAdjustment
            "maghrib" -> MaghribAdjustment
            "isha" -> IshaAdjustment
            else -> throw IllegalArgumentException("Unknown prayer adjustment: $prayer")
        }
        store.edit { it[key] = minutes.coerceIn(-30, 30) }
    }

    suspend fun saveDhikrCount(count: Int) {
        store.edit { it[DhikrCount] = count.coerceAtLeast(0) }
    }

    suspend fun saveDhikrTarget(target: Int) {
        store.edit { it[DhikrTarget] = target.coerceIn(1, 999) }
    }

    suspend fun saveCompletedJuz(count: Int) {
        store.edit { it[CompletedJuz] = count.coerceIn(0, 30) }
    }

    suspend fun saveTheme(theme: String) {
        store.edit { it[Theme] = theme }
    }

    suspend fun saveLastReadPosition(surah: Int, ayah: Int) {
        store.edit {
            it[LastReadSurah] = surah.coerceIn(1, 114)
            it[LastReadAyah] = ayah.coerceAtLeast(1)
        }
    }

    suspend fun saveQuranBookmarks(bookmarks: Set<String>) {
        store.edit { it[QuranBookmarks] = bookmarks.sorted().joinToString(",") }
    }

    suspend fun saveQuranFontSize(size: Int) {
        store.edit { it[QuranFontSize] = size.coerceIn(20, 40) }
    }

    private companion object {
        val DhikrCount = intPreferencesKey("dhikr_count")
        val DhikrTarget = intPreferencesKey("dhikr_target")
        val CompletedJuz = intPreferencesKey("completed_juz")
        val Theme = stringPreferencesKey("theme")
        val LastReadSurah = intPreferencesKey("quran_last_surah")
        val LastReadAyah = intPreferencesKey("quran_last_ayah")
        val QuranBookmarks = stringPreferencesKey("quran_bookmarks")
        val QuranFontSize = intPreferencesKey("quran_font_size")
        val PrayerLocationName = stringPreferencesKey("prayer_location_name")
        val PrayerLatitude = androidx.datastore.preferences.core.doublePreferencesKey("prayer_latitude")
        val PrayerLongitude = androidx.datastore.preferences.core.doublePreferencesKey("prayer_longitude")
        val PrayerTimeZone = stringPreferencesKey("prayer_time_zone")
        val PrayerCalculationMethod = stringPreferencesKey("prayer_calculation_method")
        val PrayerMadhab = stringPreferencesKey("prayer_madhab")
        val FajrAdjustment = intPreferencesKey("prayer_adjustment_fajr")
        val SunriseAdjustment = intPreferencesKey("prayer_adjustment_sunrise")
        val DhuhrAdjustment = intPreferencesKey("prayer_adjustment_dhuhr")
        val AsrAdjustment = intPreferencesKey("prayer_adjustment_asr")
        val MaghribAdjustment = intPreferencesKey("prayer_adjustment_maghrib")
        val IshaAdjustment = intPreferencesKey("prayer_adjustment_isha")
    }
}
