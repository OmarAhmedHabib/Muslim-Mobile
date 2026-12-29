package com.muslim.app

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.muslim.app.data.AppPreferences
import com.muslim.app.quran.QuranData
import com.muslim.app.quran.ui.QuranScreen
import com.muslim.app.prayer.ui.PrayerCard
import com.muslim.app.prayer.ui.PrayerSettingsScreen
import com.muslim.app.ui.AppViewModel
import com.muslim.app.ui.theme.MuslimTheme
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.time.LocalTime
import java.time.ZoneId

private enum class Destination(val label: String) {
    Home("الرئيسية"),
    Quran("القرآن"),
    Dhikr("الأذكار"),
    Settings("المزيد")
}

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<AppViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val preferences by viewModel.preferences.collectAsState()
            val quranData by viewModel.quran.collectAsState()
            val quranError by viewModel.quranError.collectAsState()
            val darkTheme = when (preferences.theme) {
                "light" -> false
                "dark" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            SideEffect {
                window.statusBarColor = if (darkTheme) android.graphics.Color.rgb(25, 29, 25)
                else android.graphics.Color.rgb(247, 244, 237)
                window.navigationBarColor = if (darkTheme) android.graphics.Color.rgb(25, 29, 25)
                else android.graphics.Color.rgb(247, 244, 237)
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }

            MuslimTheme(darkTheme = darkTheme) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl
                ) {
                    MuslimApp(
                        preferences = preferences,
                        quranData = quranData,
                        quranError = quranError,
                        onIncrementDhikr = viewModel::incrementDhikr,
                        onResetDhikr = viewModel::resetDhikr,
                        onChooseTarget = viewModel::chooseDhikrTarget,
                        onChangeJuz = viewModel::changeCompletedJuz,
                        onChooseTheme = viewModel::chooseTheme,
                        onSaveQuranPosition = viewModel::saveLastReadPosition,
                        onToggleQuranBookmark = viewModel::toggleQuranBookmark,
                        onChangeQuranFontSize = viewModel::chooseQuranFontSize,
                        onRetryQuranLoad = viewModel::retryQuranLoad,
                        onChoosePrayerLocation = viewModel::choosePrayerLocation,
                        onChoosePrayerCalculation = viewModel::choosePrayerCalculation,
                        onChangePrayerAdjustment = viewModel::changePrayerAdjustment,
                        onRequestCurrentLocation = ::requestCurrentLocation
                    )
                }
            }
        }
    }

    private fun requestCurrentLocation(
        onSuccess: (Double, Double, String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val hasPermission =
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            onFailure("إذن الموقع غير متاح. اختر مدينة يدويًا أو امنح إذن الموقع أثناء الاستخدام.")
            return
        }
        try {
            LocationServices.getFusedLocationProviderClient(this)
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
                .addOnSuccessListener { location ->
                    if (location == null) {
                        onFailure("لم يتوفر موقع حالي. تحقق من خدمات الموقع أو اختر مدينة يدويًا.")
                    } else {
                        onSuccess(location.latitude, location.longitude, ZoneId.systemDefault().id)
                    }
                }
                .addOnFailureListener { failure ->
                    onFailure(failure.localizedMessage ?: "تعذر الحصول على الموقع الحالي. يمكنك اختيار مدينة يدويًا.")
                }
        } catch (_: SecurityException) {
            onFailure("إذن الموقع غير متاح الآن. اختر مدينة يدويًا أو امنح إذن الموقع أثناء الاستخدام.")
        }
    }
}

@Composable
private fun MuslimApp(
    preferences: AppPreferences,
    quranData: QuranData?,
    quranError: String?,
    onIncrementDhikr: () -> Unit,
    onResetDhikr: () -> Unit,
    onChooseTarget: (Int) -> Unit,
    onChangeJuz: (Int) -> Unit,
    onChooseTheme: (String) -> Unit,
    onSaveQuranPosition: (Int, Int) -> Unit,
    onToggleQuranBookmark: (String) -> Unit,
    onChangeQuranFontSize: (Int) -> Unit,
    onRetryQuranLoad: () -> Unit,
    onChoosePrayerLocation: (String, Double, Double, String) -> Unit,
    onChoosePrayerCalculation: (String, String) -> Unit,
    onChangePrayerAdjustment: (String, Int) -> Unit,
    onRequestCurrentLocation: ((Double, Double, String) -> Unit, (String) -> Unit) -> Unit
) {
    var destination by rememberSaveable { mutableStateOf(Destination.Home) }
    var showKhatma by rememberSaveable { mutableStateOf(false) }
    var showPrayerSettings by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showKhatma || showPrayerSettings) {
        if (showKhatma) showKhatma = false else showPrayerSettings = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                Destination.entries.forEach { item ->
                    val icon = when (item) {
                        Destination.Home -> Icons.Filled.Home
                        Destination.Quran -> Icons.Filled.MenuBook
                        Destination.Dhikr -> Icons.Filled.SelfImprovement
                        Destination.Settings -> Icons.Filled.MoreHoriz
                    }
                    NavigationBarItem(
                        selected = destination == item && !showKhatma && !showPrayerSettings,
                        onClick = {
                            destination = item
                            showKhatma = false
                            showPrayerSettings = false
                        },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(item.label, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { contentPadding ->
        if (destination == Destination.Quran && !showKhatma) {
            Column(
                modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 22.dp).padding(top = 18.dp, bottom = 8.dp)
            ) {
                BrandHeader(title = Destination.Quran.label)
                Spacer(Modifier.height(16.dp))
                QuranScreen(
                    data = quranData,
                    loadError = quranError,
                    preferences = preferences,
                    onSavePosition = onSaveQuranPosition,
                    onToggleBookmark = onToggleQuranBookmark,
                    onChangeFontSize = onChangeQuranFontSize,
                    onRetryLoad = onRetryQuranLoad,
                    modifier = Modifier.weight(1f)
                )
            }
        } else Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(top = 18.dp, bottom = 28.dp)
        ) {
            BrandHeader(
                title = when {
                    showKhatma -> "الختمة"
                    showPrayerSettings -> "مواقيت الصلاة"
                    destination == Destination.Settings -> "الإعدادات"
                    else -> destination.label
                },
                onBack = when {
                    showKhatma -> ({ showKhatma = false })
                    showPrayerSettings -> ({ showPrayerSettings = false })
                    else -> null
                }
            )
            Spacer(Modifier.height(24.dp))
            when {
                showKhatma -> KhatmaScreen(preferences, onChangeJuz)
                showPrayerSettings -> PrayerSettingsScreen(
                    preferences = preferences,
                    onChooseLocation = onChoosePrayerLocation,
                    onChooseCalculation = onChoosePrayerCalculation,
                    onChangeAdjustment = onChangePrayerAdjustment,
                    onCurrentLocation = onRequestCurrentLocation
                )
                destination == Destination.Home -> HomeScreen(
                    preferences = preferences,
                    onOpenQuran = { destination = Destination.Quran },
                    onOpenDhikr = { destination = Destination.Dhikr },
                    onOpenKhatma = { showKhatma = true },
                    onOpenPrayerSettings = { showPrayerSettings = true }
                )
                destination == Destination.Quran -> Unit
                destination == Destination.Dhikr -> DhikrScreen(
                    preferences = preferences,
                    onIncrement = onIncrementDhikr,
                    onReset = onResetDhikr,
                    onChooseTarget = onChooseTarget
                )
                else -> SettingsScreen(preferences.theme, onChooseTheme) { showPrayerSettings = true }
            }
        }
    }
}

@Composable
private fun BrandHeader(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "مُسْلِم",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onBack != null) {
            TextButton(onClick = onBack) {
                Text("العودة")
            }
        } else {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(11.dp).size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    preferences: AppPreferences,
    onOpenQuran: () -> Unit,
    onOpenDhikr: () -> Unit,
    onOpenKhatma: () -> Unit,
    onOpenPrayerSettings: () -> Unit
) {
    val greeting = when (LocalTime.now().hour) {
        in 4..11 -> "صباح الخير"
        in 12..17 -> "مساء الخير"
        else -> "حيّاك الله"
    }
    Text(greeting, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(5.dp))
    Text(
        "خذ من يومك لحظةً للسكينة.",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(19.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(role = Role.Button, onClick = onOpenQuran)
    ) {
        Box {
            ArchOrnament(Modifier.align(Alignment.CenterEnd).size(190.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 23.dp, vertical = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .width(25.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "وِردُ اليوم",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(Modifier.height(13.dp))
                Text(
                    "صفحةٌ تُقرأ\nوقلبٌ يطمئن",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 34.sp,
                    modifier = Modifier.fillMaxWidth(0.78f)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "اختر سورة من الفهرس وابدأ على مهل",
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.76f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "استكشف الفهرس",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("←", color = MaterialTheme.colorScheme.secondary, fontSize = 20.sp)
                }
            }
        }
    }

    Spacer(Modifier.height(29.dp))
    PrayerCard(preferences, onOpenPrayerSettings)
    Spacer(Modifier.height(24.dp))
    SectionHeading(title = "مساحتك اليومية", subtitle = "عاداتك محفوظة على هذا الجهاز")
    Spacer(Modifier.height(8.dp))
    HomeAction(
        icon = Icons.Filled.SelfImprovement,
        title = "الأذكار",
        detail = "${arabicDigits(preferences.dhikrCount)} تسبيحة · الهدف ${arabicDigits(preferences.dhikrTarget)}",
        onClick = onOpenDhikr
    )
    Box(Modifier.fillMaxWidth().padding(start = 52.dp).height(1.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)))
    HomeAction(
        icon = Icons.Filled.MenuBook,
        title = "فهرس القرآن",
        detail = "اقرأ القرآن كاملًا دون اتصال",
        onClick = onOpenQuran
    )
    Spacer(Modifier.height(27.dp))
    KhatmaSummary(preferences, onOpenKhatma)
}

@Composable
private fun ArchOrnament(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val center = Offset(size.width * 0.78f, size.height * 0.53f)
        listOf(0.34f, 0.49f, 0.65f).forEach { scale ->
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = size.minDimension * scale,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }
        drawLine(
            color = Color.White.copy(alpha = 0.13f),
            start = Offset(size.width * 0.58f, size.height * 0.08f),
            end = Offset(size.width * 0.58f, size.height * 0.92f),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String? = null) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (subtitle != null) {
            Spacer(Modifier.height(3.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HomeAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(11.dp).size(21.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("‹", fontSize = 26.sp, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun KhatmaSummary(preferences: AppPreferences, onClick: () -> Unit) {
    val fraction = preferences.completedJuz / 30f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 17.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AutoStories, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(9.dp))
            Text("مسار الختمة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(
                "${arabicDigits(preferences.completedJuz)}",
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(" / ٣٠ جزءًا", color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = fraction,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.13f)
        )
        Spacer(Modifier.height(9.dp))
        Text(
            "تابع من حيث وصلت",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun DhikrScreen(
    preferences: AppPreferences,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onChooseTarget: (Int) -> Unit
) {
    var targetMenuExpanded by remember { mutableStateOf(false) }
    val progress = (preferences.dhikrCount.toFloat() / preferences.dhikrTarget).coerceIn(0f, 1f)

    Text("وردٌ صغير، وأثرٌ يبقى.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(7.dp))
    Text("عداد محلي بسيط؛ يُحفظ على هذا الجهاز.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(20.dp))

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "سُبْحَانَ اللهِ",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(22.dp))
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    arabicDigits(preferences.dhikrCount),
                    modifier = Modifier.padding(horizontal = 42.dp, vertical = 25.dp),
                    fontSize = 43.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(19.dp))
            Text(
                if (preferences.dhikrCount >= preferences.dhikrTarget) "بلغت الهدف — زد ما شئت"
                else "من أصل ${arabicDigits(preferences.dhikrTarget)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(19.dp))
            Button(
                onClick = onIncrement,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text("تسبيحة جديدة", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box {
                    OutlinedButton(onClick = { targetMenuExpanded = true }, shape = RoundedCornerShape(13.dp)) {
                        Text("الهدف ${arabicDigits(preferences.dhikrTarget)}")
                    }
                    DropdownMenu(
                        expanded = targetMenuExpanded,
                        onDismissRequest = { targetMenuExpanded = false }
                    ) {
                        listOf(33, 99, 100).forEach { target ->
                            DropdownMenuItem(
                                text = { Text("${arabicDigits(target)} تسبيحة") },
                                onClick = {
                                    onChooseTarget(target)
                                    targetMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedButton(onClick = onReset, shape = RoundedCornerShape(13.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("تصفير")
                }
            }
        }
    }
}

@Composable
private fun KhatmaScreen(preferences: AppPreferences, onChangeJuz: (Int) -> Unit) {
    Text("خطوةٌ وراء خطوة.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(7.dp))
    Text(
        "سجّل الأجزاء التي أتممتها بنفسك. لا يوجد موعد إنهاء محسوب.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(19.dp))
    val progress = preferences.completedJuz / 30f
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("الأجزاء المكتملة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    arabicDigits(preferences.completedJuz),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text("من ٣٠ جزءًا", modifier = Modifier.padding(bottom = 9.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(25.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onChangeJuz(-1) },
                    enabled = preferences.completedJuz > 0,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("إنقاص جزء")
                }
                Button(
                    onClick = { onChangeJuz(1) },
                    enabled = preferences.completedJuz < 30,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("إتمام جزء")
                }
            }
        }
    }
    Spacer(Modifier.height(13.dp))
    InfoCard(
        title = "متابعة يدوية",
        body = "هذا السجلّ للتذكير الشخصي فقط، ولا يحدد موضع القراءة أو يتحقق من التلاوة."
    )
}

@Composable
private fun SettingsScreen(theme: String, onChooseTheme: (String) -> Unit, onOpenPrayerSettings: () -> Unit) {
    Text("تفضيلات هادئة.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(7.dp))
    Text("اختياراتك وبياناتك تبقى محلية.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(20.dp))
    ThemePreference(theme, onChooseTheme)
    Spacer(Modifier.height(20.dp))
    HomeAction(
        icon = Icons.Filled.Settings,
        title = "مواقيت الصلاة",
        detail = "الموقع وطريقة الحساب والمذهب والتعديلات",
        onClick = onOpenPrayerSettings
    )
    Spacer(Modifier.height(10.dp))
    SectionHeading("حول هذا الإصدار")
    Spacer(Modifier.height(11.dp))
    InfoCard(
        title = "يعمل دون حساب",
        body = "لا يتطلب التطبيق تسجيل دخول. لا يُطلب إذن الموقع عند التشغيل؛ إذن الموقع الأمامي يُطلب فقط عند اختيار الموقع الحالي. لا تُرسل بيانات الموقع أو التفضيلات إلى خادم."
    )
    Spacer(Modifier.height(10.dp))
    InfoCard(
        title = "ما لم يُضف بعد",
        body = "مواقيت الصلاة المحلية متاحة. تنبيهات الصلاة غير مفعّلة بعد؛ لا تُجدول إشعارات. التلاوة الصوتية في الخلفية والبث والتنزيلات مراحل لاحقة."
    )
    Spacer(Modifier.height(10.dp))
    InfoCard(
        title = "نص القرآن ومصدره",
        body = "نص Tanzil Uthmani 1.1 وبيانات التنقل يعملان دون اتصال. النص محفوظ حرفيًا، مع الإسناد وشروط الترخيص في شاشة القرآن."
    )
}

@Composable
private fun ThemePreference(theme: String, onChooseTheme: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val current = when (theme) {
        "light" -> "فاتح"
        "dark" -> "داكن"
        else -> "حسب النظام"
    }
    Card(
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = true }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Settings, null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("المظهر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(current, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("تغيير", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                listOf("system" to "حسب النظام", "light" to "فاتح", "dark" to "داكن").forEach { (value, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        leadingIcon = if (theme == value) ({ Icon(Icons.Filled.CheckCircle, null) }) else null,
                        onClick = {
                            onChooseTheme(value)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyMessage(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            message,
            modifier = Modifier.padding(18.dp),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun arabicDigits(value: Int): String =
    value.toString().map { digit ->
        if (digit in '0'..'9') ('٠'.code + (digit.code - '0'.code)).toChar() else digit
    }.joinToString("")
