package com.muslim.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.muslim.app.data.AppPreferences
import com.muslim.app.data.AppPreferencesRepository
import com.muslim.app.quran.QuranData
import com.muslim.app.quran.QuranRepository
import org.xmlpull.v1.XmlPullParserException
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppPreferencesRepository(application)
    private val quranRepository = QuranRepository(application)
    private val mutablePreferences = MutableStateFlow(AppPreferences())
    val preferences: StateFlow<AppPreferences> = mutablePreferences.asStateFlow()
    private val mutableQuran = MutableStateFlow<QuranData?>(null)
    val quran: StateFlow<QuranData?> = mutableQuran.asStateFlow()
    private val mutableQuranError = MutableStateFlow<String?>(null)
    val quranError: StateFlow<String?> = mutableQuranError.asStateFlow()

    init {
        viewModelScope.launch {
            repository.preferences.collect { mutablePreferences.value = it }
        }
        retryQuranLoad()
    }

    fun incrementDhikr() {
        mutablePreferences.update {
            if (it.dhikrCount == Int.MAX_VALUE) it else it.copy(dhikrCount = it.dhikrCount + 1)
        }
        persist { repository.saveDhikrCount(mutablePreferences.value.dhikrCount) }
    }

    fun resetDhikr() {
        mutablePreferences.update { it.copy(dhikrCount = 0) }
        persist { repository.saveDhikrCount(0) }
    }

    fun chooseDhikrTarget(target: Int) {
        mutablePreferences.update { it.copy(dhikrTarget = target) }
        persist { repository.saveDhikrTarget(target) }
    }

    fun changeCompletedJuz(delta: Int) {
        mutablePreferences.update {
            it.copy(completedJuz = (it.completedJuz + delta).coerceIn(0, 30))
        }
        persist { repository.saveCompletedJuz(mutablePreferences.value.completedJuz) }
    }

    fun chooseTheme(theme: String) {
        mutablePreferences.update { it.copy(theme = theme) }
        persist { repository.saveTheme(theme) }
    }

    fun choosePrayerLocation(name: String, latitude: Double, longitude: Double, timeZone: String) {
        mutablePreferences.update {
            it.copy(
                prayerLocationName = name,
                prayerLatitude = latitude,
                prayerLongitude = longitude,
                prayerTimeZone = timeZone
            )
        }
        persist { repository.savePrayerLocation(name, latitude, longitude, timeZone) }
    }

    fun choosePrayerCalculation(method: String, madhab: String) {
        mutablePreferences.update {
            it.copy(prayerCalculationMethod = method, prayerMadhab = madhab)
        }
        persist { repository.savePrayerCalculation(method, madhab) }
    }

    fun changePrayerAdjustment(prayer: String, minutes: Int) {
        val adjustment = minutes.coerceIn(-30, 30)
        mutablePreferences.update {
            when (prayer) {
                "fajr" -> it.copy(fajrAdjustment = adjustment)
                "sunrise" -> it.copy(sunriseAdjustment = adjustment)
                "dhuhr" -> it.copy(dhuhrAdjustment = adjustment)
                "asr" -> it.copy(asrAdjustment = adjustment)
                "maghrib" -> it.copy(maghribAdjustment = adjustment)
                "isha" -> it.copy(ishaAdjustment = adjustment)
                else -> it
            }
        }
        persist { repository.savePrayerAdjustment(prayer, adjustment) }
    }

    fun saveLastReadPosition(surah: Int, ayah: Int) {
        val current = mutablePreferences.value
        if (current.lastReadSurah == surah && current.lastReadAyah == ayah) return
        mutablePreferences.update { it.copy(lastReadSurah = surah, lastReadAyah = ayah) }
        persist { repository.saveLastReadPosition(surah, ayah) }
    }

    fun toggleQuranBookmark(key: String) {
        val updated = mutablePreferences.value.quranBookmarks.toMutableSet().apply {
            if (!add(key)) remove(key)
        }
        mutablePreferences.update { it.copy(quranBookmarks = updated) }
        persist { repository.saveQuranBookmarks(updated) }
    }

    fun chooseQuranFontSize(size: Int) {
        val clamped = size.coerceIn(20, 40)
        mutablePreferences.update { it.copy(quranFontSize = clamped) }
        persist { repository.saveQuranFontSize(clamped) }
    }

    fun retryQuranLoad() {
        viewModelScope.launch {
            mutableQuran.value = null
            mutableQuranError.value = null
            try {
                mutableQuran.value = quranRepository.load()
            } catch (failure: IOException) {
                mutableQuranError.value = failure.localizedMessage
                    ?.takeIf { it.isNotBlank() }
                    ?: "تعذر فتح ملفات القرآن المحلية."
            } catch (failure: XmlPullParserException) {
                mutableQuranError.value = failure.localizedMessage
                    ?.takeIf { it.isNotBlank() }
                    ?: "تعذر قراءة بيانات التنقل للقرآن."
            }
        }
    }

    private fun persist(write: suspend () -> Unit) {
        viewModelScope.launch { write() }
    }
}
