package com.muslim.app.prayer.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muslim.app.data.AppPreferences
import com.muslim.app.prayer.calculatePrayerDay
import com.muslim.app.prayer.calculationMethodLabel
import com.muslim.app.prayer.formatCountdown
import com.muslim.app.prayer.formatPrayerTime
import com.muslim.app.prayer.prayerCities
import com.muslim.app.prayer.prayerMethodChoices
import com.muslim.app.prayer.snapshot
import kotlinx.coroutines.delay
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId

@Composable
fun PrayerCard(preferences: AppPreferences, onOpenSettings: () -> Unit) {
    val now = rememberCurrentInstant()
    val day = rememberPrayerSnapshot(preferences, now)
    Card(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenSettings),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(17.dp)) {
            Text("مواقيت الصلاة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (day == null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "اختر مدينة أو أدخل موقعك لعرض مواقيت محسوبة محليًا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onOpenSettings) { Text("إعداد الموقع وطريقة الحساب") }
            } else {
                Spacer(Modifier.height(3.dp))
                Text(
                    "${day.location} · ${day.methodLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "الصلاة القادمة: ${day.next.label} · ${formatPrayerTime(day.next.time, day.timeZone)}",
                    fontWeight = FontWeight.SemiBold
                )
                Text("المتبقي ${formatCountdown(day.remainingSeconds)}", color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                day.moments.forEach { moment ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(moment.label, style = MaterialTheme.typography.bodySmall)
                        Text(formatPrayerTime(moment.time, day.timeZone), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun PrayerSettingsScreen(
    preferences: AppPreferences,
    onChooseLocation: (String, Double, Double, String) -> Unit,
    onChooseCalculation: (String, String) -> Unit,
    onChangeAdjustment: (String, Int) -> Unit,
    onCurrentLocation: (onSuccess: (Double, Double, String) -> Unit, onFailure: (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            onCurrentLocation(
                { lat, lon, zone -> onChooseLocation("الموقع الحالي · إحداثيات", lat, lon, zone); status = null },
                { status = it }
            )
        } else {
            status = "لم يُمنح إذن الموقع. يمكنك المتابعة باختيار مدينة يدويًا."
        }
    }
    var cityMenu by remember { mutableStateOf(false) }
    var methodMenu by remember { mutableStateOf(false) }
    var madhabMenu by remember { mutableStateOf(false) }
    var latitude by rememberSaveable(preferences.prayerLatitude) {
        mutableStateOf(preferences.prayerLatitude?.toString().orEmpty())
    }
    var longitude by rememberSaveable(preferences.prayerLongitude) {
        mutableStateOf(preferences.prayerLongitude?.toString().orEmpty())
    }
    var timeZone by rememberSaveable(preferences.prayerTimeZone) {
        mutableStateOf(preferences.prayerTimeZone ?: ZoneId.systemDefault().id)
    }

    Text("الموقع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(
        "لا يُطلب إذن عند التشغيل. استخدم اختيارًا يدويًا أو اطلب موقع الجهاز عند الحاجة فقط.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    OutlinedButton(onClick = { cityMenu = true }) {
        Text(preferences.prayerLocationName ?: "اختر مدينة")
    }
    DropdownMenu(expanded = cityMenu, onDismissRequest = { cityMenu = false }) {
        prayerCities.forEach { city ->
            DropdownMenuItem(
                text = {
                    Column {
                        Text(city.name)
                        Text(
                            "%.4f, %.4f · %s".format(city.latitude, city.longitude, city.timeZone),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                onClick = {
                    cityMenu = false
                    onChooseLocation(city.name, city.latitude, city.longitude, city.timeZone)
                    latitude = city.latitude.toString()
                    longitude = city.longitude.toString()
                    timeZone = city.timeZone
                    status = null
                }
            )
        }
    }
    TextButton(onClick = {
        val hasPermission =
            androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            onCurrentLocation(
                { lat, lon, zone -> onChooseLocation("الموقع الحالي · إحداثيات", lat, lon, zone); status = null },
                { status = it }
            )
        } else {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }) { Text("استخدام موقعي الحالي") }
    status?.let {
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    Spacer(Modifier.height(8.dp))
    Text("إحداثيات ووقت يدوي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    OutlinedTextField(
        value = latitude,
        onValueChange = { latitude = it },
        label = { Text("خط العرض") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = longitude,
        onValueChange = { longitude = it },
        label = { Text("خط الطول") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = timeZone,
        onValueChange = { timeZone = it },
        label = { Text("منطقة IANA الزمنية، مثل Asia/Amman") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Button(onClick = {
        val lat = latitude.toDoubleOrNull()
        val lon = longitude.toDoubleOrNull()
        val zone = try { ZoneId.of(timeZone.trim()) } catch (_: DateTimeException) { null }
        status = when {
            lat == null || lat !in -90.0..90.0 -> "أدخل خط عرض بين ‎-90 و90."
            lon == null || lon !in -180.0..180.0 -> "أدخل خط طول بين ‎-180 و180."
            zone == null -> "أدخل اسم منطقة زمنية IANA صالحًا."
            else -> null
        }
        if (status == null) onChooseLocation("إحداثيات يدوية", lat!!, lon!!, zone!!.id)
    }) { Text("حفظ الإحداثيات") }

    Spacer(Modifier.height(18.dp))
    Text("طريقة الحساب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(
        "الموقع: ${preferences.prayerLocationName ?: "غير محدد"}" +
            (preferences.prayerLatitude?.let { " · %.4f, %.4f".format(it, preferences.prayerLongitude) } ?: "") +
            (preferences.prayerTimeZone?.let { " · $it" } ?: ""),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedButton(onClick = { methodMenu = true }) {
        Text(calculationMethodLabel(preferences.prayerCalculationMethod))
    }
    DropdownMenu(expanded = methodMenu, onDismissRequest = { methodMenu = false }) {
        prayerMethodChoices.forEach { (id, label) ->
            DropdownMenuItem(text = { Text(label) }, onClick = {
                methodMenu = false
                onChooseCalculation(id, preferences.prayerMadhab)
            })
        }
    }
    OutlinedButton(onClick = { madhabMenu = true }) {
        Text(if (preferences.prayerMadhab == "HANAFI") "المذهب الحنفي · عصر متأخر" else "المذهب الشافعي · عصر أبكر")
    }
    DropdownMenu(expanded = madhabMenu, onDismissRequest = { madhabMenu = false }) {
        DropdownMenuItem(text = { Text("الشافعي · عصر أبكر") }, onClick = {
            madhabMenu = false
            onChooseCalculation(preferences.prayerCalculationMethod, "SHAFI")
        })
        DropdownMenuItem(text = { Text("الحنفي · عصر متأخر") }, onClick = {
            madhabMenu = false
            onChooseCalculation(preferences.prayerCalculationMethod, "HANAFI")
        })
    }

    val now = rememberCurrentInstant()
    val day = rememberPrayerSnapshot(preferences, now)
    day?.let {
        Spacer(Modifier.height(10.dp))
        Text("مواقيت اليوم", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        it.moments.forEach { moment ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(moment.label)
                Text(formatPrayerTime(moment.time, it.timeZone))
            }
        }
        Text("الصلاة القادمة: ${it.next.label} · المتبقي ${formatCountdown(it.remainingSeconds)}")
    }
    Spacer(Modifier.height(10.dp))
    Text("تعديل الدقائق (من ‎-30 إلى +30)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    listOf(
        Triple("fajr", "الفجر", preferences.fajrAdjustment),
        Triple("sunrise", "الشروق", preferences.sunriseAdjustment),
        Triple("dhuhr", "الظهر", preferences.dhuhrAdjustment),
        Triple("asr", "العصر", preferences.asrAdjustment),
        Triple("maghrib", "المغرب", preferences.maghribAdjustment),
        Triple("isha", "العشاء", preferences.ishaAdjustment)
    ).forEach { (id, label, value) ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f))
            TextButton(onClick = { onChangeAdjustment(id, value - 1) }) { Text("−") }
            Text("${if (value > 0) "+" else ""}$value")
            TextButton(onClick = { onChangeAdjustment(id, value + 1) }) { Text("+") }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "تنبيهات الصلاة غير مفعّلة في هذه المرحلة؛ لن تُجدول أي إشعارات.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun rememberCurrentInstant(): Instant {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = Instant.now()
        }
    }
    return now
}

@Composable
private fun rememberPrayerSnapshot(preferences: AppPreferences, now: Instant): com.muslim.app.prayer.PrayerDaySnapshot? {
    val dayKey = preferences.prayerTimeZone
        ?.let(ZoneId::of)
        ?.let { now.atZone(it).toLocalDate() }
    val schedule = remember(preferences, dayKey) { calculatePrayerDay(preferences, now) }
    return schedule?.snapshot(now)
}
