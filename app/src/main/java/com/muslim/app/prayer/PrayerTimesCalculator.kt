package com.muslim.app.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.data.DateComponents
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.muslim.app.data.AppPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PrayerMoment(val id: String, val label: String, val time: Instant, val isPrayer: Boolean = true)

data class PrayerDay(
    val location: String,
    val timeZone: ZoneId,
    val methodLabel: String,
    val moments: List<PrayerMoment>,
    val tomorrowFajr: PrayerMoment
)

data class PrayerDaySnapshot(
    val location: String,
    val timeZone: ZoneId,
    val methodLabel: String,
    val moments: List<PrayerMoment>,
    val next: PrayerMoment,
    val remainingSeconds: Long
)

private val methods = mapOf(
    "MUSLIM_WORLD_LEAGUE" to ("رابطة العالم الإسلامي" to CalculationMethod.MUSLIM_WORLD_LEAGUE),
    "EGYPTIAN" to ("الهيئة المصرية العامة للمساحة" to CalculationMethod.EGYPTIAN),
    "KARACHI" to ("جامعة العلوم الإسلامية، كراتشي" to CalculationMethod.KARACHI),
    "UMM_AL_QURA" to ("أم القرى، مكة" to CalculationMethod.UMM_AL_QURA),
    "DUBAI" to ("دبي" to CalculationMethod.DUBAI),
    "QATAR" to ("قطر" to CalculationMethod.QATAR),
    "KUWAIT" to ("الكويت" to CalculationMethod.KUWAIT),
    "MOONSIGHTING_COMMITTEE" to ("لجنة رؤية الهلال" to CalculationMethod.MOON_SIGHTING_COMMITTEE),
    "SINGAPORE" to ("سنغافورة" to CalculationMethod.SINGAPORE),
    "NORTH_AMERICA" to ("أمريكا الشمالية" to CalculationMethod.NORTH_AMERICA)
)

fun calculationMethodLabel(id: String): String = methods[id]?.first ?: methods.getValue("MUSLIM_WORLD_LEAGUE").first

fun calculatePrayerDay(preferences: AppPreferences, now: Instant): PrayerDay? {
    val latitude = preferences.prayerLatitude ?: return null
    val longitude = preferences.prayerLongitude ?: return null
    val zone = preferences.prayerTimeZone?.let(ZoneId::of) ?: return null
    val date = LocalDate.ofInstant(now, zone)
    val method = methods[preferences.prayerCalculationMethod] ?: methods.getValue("MUSLIM_WORLD_LEAGUE")
    val params = method.second.getParameters()
    params.madhab = if (preferences.prayerMadhab == "HANAFI") Madhab.HANAFI else Madhab.SHAFI
    val calculated = PrayerTimes(
        Coordinates(latitude, longitude),
        DateComponents(date.year, date.monthValue, date.dayOfMonth),
        params
    )
    val moments = listOf(
        PrayerMoment("fajr", "الفجر", calculated.fajr.toInstant().plusSeconds(preferences.fajrAdjustment * 60L)),
        PrayerMoment("sunrise", "الشروق", calculated.sunrise.toInstant().plusSeconds(preferences.sunriseAdjustment * 60L), false),
        PrayerMoment("dhuhr", "الظهر", calculated.dhuhr.toInstant().plusSeconds(preferences.dhuhrAdjustment * 60L)),
        PrayerMoment("asr", "العصر", calculated.asr.toInstant().plusSeconds(preferences.asrAdjustment * 60L)),
        PrayerMoment("maghrib", "المغرب", calculated.maghrib.toInstant().plusSeconds(preferences.maghribAdjustment * 60L)),
        PrayerMoment("isha", "العشاء", calculated.isha.toInstant().plusSeconds(preferences.ishaAdjustment * 60L))
    )
    val tomorrow = date.plusDays(1)
    val tomorrowPrayer = PrayerTimes(
        Coordinates(latitude, longitude),
        DateComponents(tomorrow.year, tomorrow.monthValue, tomorrow.dayOfMonth),
        method.second.getParameters().apply {
            madhab = if (preferences.prayerMadhab == "HANAFI") Madhab.HANAFI else Madhab.SHAFI
        }
    )
    return PrayerDay(
        preferences.prayerLocationName ?: "موقع مخصص",
        zone,
        method.first,
        moments,
        PrayerMoment(
            "fajr",
            "الفجر",
            tomorrowPrayer.fajr.toInstant().plusSeconds(preferences.fajrAdjustment * 60L)
        )
    )
}

fun PrayerDay.snapshot(now: Instant): PrayerDaySnapshot {
    val next = moments.firstOrNull { it.isPrayer && it.time > now } ?: tomorrowFajr
    return PrayerDaySnapshot(
        location,
        timeZone,
        methodLabel,
        moments,
        next,
        (next.time.epochSecond - now.epochSecond).coerceAtLeast(0)
    )
}

fun formatPrayerTime(instant: Instant, zone: ZoneId): String =
    DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()).withZone(zone).format(instant)

fun formatCountdown(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainingSeconds = seconds % 60
    return "%02d:%02d:%02d".format(Locale.ROOT, hours, minutes, remainingSeconds)
}

data class PrayerCity(val name: String, val latitude: Double, val longitude: Double, val timeZone: String)

val prayerCities = listOf(
    PrayerCity("مكة المكرمة", 21.3891, 39.8579, "Asia/Riyadh"),
    PrayerCity("المدينة المنورة", 24.5247, 39.5692, "Asia/Riyadh"),
    PrayerCity("الرياض", 24.7136, 46.6753, "Asia/Riyadh"),
    PrayerCity("القاهرة", 30.0444, 31.2357, "Africa/Cairo"),
    PrayerCity("عمّان", 31.9539, 35.9106, "Asia/Amman"),
    PrayerCity("إسطنبول", 41.0082, 28.9784, "Europe/Istanbul"),
    PrayerCity("لندن", 51.5072, -0.1276, "Europe/London"),
    PrayerCity("نيويورك", 40.7128, -74.0060, "America/New_York"),
    PrayerCity("كوالالمبور", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
    PrayerCity("جاكرتا", -6.2088, 106.8456, "Asia/Jakarta")
)

val prayerMethodChoices: List<Pair<String, String>> = methods.map { it.key to it.value.first }
