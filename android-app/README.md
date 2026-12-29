# Muslim — Android

Native Arabic/RTL Android app built with Kotlin, Jetpack Compose, and Material 3. It targets Android 35, supports Android 8.0/API 26 and later, and uses Java 17.

## Implemented

- Offline Uthmani Quran text, surah index, search, bookmarks, reading position, and Quran metadata navigation.
- Locally persisted dhikr counter and manual khatma progress.
- Light, dark, and system theme choices.
- Local prayer times calculated by the verified [Batoul Apps Adhan Java library](https://github.com/batoulapps/adhan-java), version `com.batoulapps.adhan:adhan:1.2.1` (MIT; high-precision astronomical calculations). Includes Fajr, sunrise, Dhuhr, Asr, Maghrib, Isha, next prayer, and a foreground one-second countdown.
- Manual selection from Makkah, Madinah, Riyadh, Cairo, Amman, Istanbul, London, New York, Kuala Lumpur, and Jakarta. Each city is shown with its coordinates and IANA time zone. Custom coordinates and IANA time-zone entry are also available.
- Explicit current-location action using Google Play services location `21.3.0`. It requests only foreground coarse/fine location permission after the user taps the action. There is no startup request, background permission, account, or location upload. The current-location option uses the device's current IANA time zone; manually selected cities use their listed IANA zones. Dates are calculated in the selected zone.
- Calculation choices: Muslim World League, Egyptian General Authority of Survey, Karachi, Umm al-Qura, Dubai, Qatar, Kuwait, Moonsighting Committee, Singapore, and North America. Shafi/Hanafi Asr setting and per-event minute adjustments from −30 to +30 are persisted locally with DataStore.

Prayer alarms/notifications are **not implemented** in this stage. No prayer notifications are scheduled and no notification or exact-alarm permission is requested. Reliable opt-in scheduling and rescheduling after date/time/time-zone, location, calculation, reboot, and permission changes remain for a later stage.

Audio recitation, background playback, live streaming, and download/library features are also not implemented.

## Quran text attribution

The bundled Quran text is Tanzil Uthmani, version 1.1, from the [Tanzil Project](https://tanzil.net/), licensed under Creative Commons Attribution 3.0 (CC BY 3.0). The text is redistributed verbatim in `app/src/main/assets/quran-uthmani.txt`; its copyright, license, and source notice are retained in that file and in the Quran screen.

Navigation metadata is from the [official Tanzil metadata XML](https://tanzil.net/res/text/metadata/quran-data.xml), documented at [Quran Metadata](https://tanzil.net/docs/Quran_Metadata). It is retained as distributed in `app/src/main/assets/quran-data.xml`; metadata is not mixed into verse text.

## Build and verification

Install Android Studio with Android SDK Platform 35 and suitable Build Tools, and use JDK 17. From this directory:

```powershell
.\gradlew.bat help
.\gradlew.bat :app:dependencies --configuration debugRuntimeClasspath
.\gradlew.bat assembleDebug
.\scripts\verify-quran-data.ps1
```

The application ID is `com.muslim.app`. This repository does not include a signed release APK.
