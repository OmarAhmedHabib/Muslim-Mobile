package com.muslimmobile.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        setTheme(R.style.AppTheme_NoActionBar)
        super.onCreate(savedInstanceState)
        setContent {
            MuslimApplication()
        }
    }
}

private enum class Destination(val label: Int, val glyph: String) {
    HOME(R.string.nav_home, "⌂"),
    QURAN(R.string.nav_quran, "۞"),
    ATHKAR(R.string.nav_athkar, "✦"),
    BROADCAST(R.string.nav_broadcast, "◉"),
    MORE(R.string.nav_more, "⋯")
}

private enum class ThemeMode(val preference: String, val label: Int) {
    SYSTEM("system", R.string.theme_system),
    LIGHT("light", R.string.theme_light),
    DARK("dark", R.string.theme_dark)
}

@Composable
private fun MuslimApplication() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("muslim_native_preferences", Context.MODE_PRIVATE)
    }
    var selectedName by rememberSaveable { mutableStateOf(Destination.HOME.name) }
    var themePreference by remember {
        mutableStateOf(
            preferences.getString("theme_mode", ThemeMode.SYSTEM.preference)
                ?: ThemeMode.SYSTEM.preference
        )
    }
    var tasbeehCount by remember {
        mutableIntStateOf(preferences.getInt("tasbeeh_count", 0).coerceAtLeast(0))
    }
    var tasbeehGoal by remember {
        mutableIntStateOf(preferences.getInt("tasbeeh_goal", 33).coerceAtLeast(1))
    }
    val selectedDestination =
        Destination.entries.firstOrNull { it.name == selectedName } ?: Destination.HOME
    val useDarkColors = when (themePreference) {
        ThemeMode.DARK.preference -> true
        ThemeMode.LIGHT.preference -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    BackHandler(enabled = selectedDestination != Destination.HOME) {
        selectedName = Destination.HOME.name
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (useDarkColors) MuslimDarkColors else MuslimLightColors
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar {
                        Destination.entries.forEach { destination ->
                            NavigationBarItem(
                                selected = selectedDestination == destination,
                                onClick = { selectedName = destination.name },
                                icon = { Text(destination.glyph, fontSize = 18.sp) },
                                label = { Text(stringResource(destination.label)) }
                            )
                        }
                    }
                }
            ) { contentPadding ->
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (selectedDestination) {
                        Destination.HOME -> HomeScreen(
                            onSelect = { selectedName = it.name },
                            onOpenLegacy = {
                                context.startActivity(Intent(context, LegacyActivity::class.java))
                            }
                        )

                        Destination.QURAN -> LegacyFeatureScreen(
                            title = stringResource(R.string.quran_title),
                            description = stringResource(R.string.quran_migration_note),
                            onOpenLegacy = {
                                context.startActivity(Intent(context, LegacyActivity::class.java))
                            }
                        )

                        Destination.ATHKAR -> AthkarScreen(
                            count = tasbeehCount,
                            goal = tasbeehGoal,
                            onIncrement = {
                                tasbeehCount = (tasbeehCount + 1).coerceAtMost(9_999_999)
                                preferences.edit().putInt("tasbeeh_count", tasbeehCount).apply()
                            },
                            onReset = {
                                tasbeehCount = 0
                                preferences.edit().putInt("tasbeeh_count", 0).apply()
                            },
                            onChangeGoal = {
                                tasbeehGoal = if (tasbeehGoal == 33) 100 else 33
                                preferences.edit().putInt("tasbeeh_goal", tasbeehGoal).apply()
                            }
                        )

                        Destination.BROADCAST -> LegacyFeatureScreen(
                            title = stringResource(R.string.broadcast_title),
                            description = stringResource(R.string.broadcast_migration_note),
                            onOpenLegacy = {
                                context.startActivity(Intent(context, LegacyActivity::class.java))
                            }
                        )

                        Destination.MORE -> MoreScreen(
                            themePreference = themePreference,
                            onThemeChange = { mode ->
                                themePreference = mode.preference
                                preferences.edit().putString("theme_mode", mode.preference).apply()
                            },
                            onOpenLegacy = {
                                context.startActivity(Intent(context, LegacyActivity::class.java))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    onSelect: (Destination) -> Unit,
    onOpenLegacy: () -> Unit
) {
    val datePattern = stringResource(R.string.date_format)
    val today = LocalDate.now().format(
        DateTimeFormatter.ofPattern(datePattern, Locale.forLanguageTag("ar"))
    )

    PageColumn {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.home_greeting),
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = today,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        InfoCard(title = stringResource(R.string.home_prayer_title)) {
            Text(
                text = stringResource(R.string.home_prayer_unavailable),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Text(
            text = stringResource(R.string.home_shortcuts_title),
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedButton(
            onClick = { onSelect(Destination.QURAN) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.shortcut_quran))
        }
        OutlinedButton(
            onClick = { onSelect(Destination.ATHKAR) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.shortcut_athkar))
        }
        OutlinedButton(
            onClick = { onSelect(Destination.BROADCAST) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.shortcut_broadcast))
        }
        OutlinedButton(
            onClick = onOpenLegacy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.shortcut_library))
        }
    }
}

@Composable
private fun LegacyFeatureScreen(
    title: String,
    description: String,
    onOpenLegacy: () -> Unit
) {
    PageColumn {
        PageTitle(title)
        InfoCard(title = title) {
            Text(description, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onOpenLegacy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.open_current_experience))
            }
        }
    }
}

@Composable
private fun AthkarScreen(
    count: Int,
    goal: Int,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onChangeGoal: () -> Unit
) {
    PageColumn {
        PageTitle(stringResource(R.string.athkar_title))
        Text(
            text = stringResource(R.string.athkar_migration_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        InfoCard(title = stringResource(R.string.tasbeeh_name)) {
            Text(
                text = stringResource(R.string.tasbeeh_count, count),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.tasbeeh_progress, count.coerceAtMost(goal), goal),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            LinearProgressIndicator(
                progress = (count.toFloat() / goal).coerceIn(0f, 1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            )
            Button(onClick = onIncrement, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.tasbeeh_increment))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.tasbeeh_reset))
                }
                OutlinedButton(onClick = onChangeGoal, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.tasbeeh_change_goal, if (goal == 33) 100 else 33))
                }
            }
        }
        Text(
            text = stringResource(R.string.tasbeeh_saved_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MoreScreen(
    themePreference: String,
    onThemeChange: (ThemeMode) -> Unit,
    onOpenLegacy: () -> Unit
) {
    PageColumn {
        PageTitle(stringResource(R.string.more_title))
        InfoCard(title = stringResource(R.string.theme_title)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = themePreference == mode.preference,
                    onClick = { onThemeChange(mode) },
                    label = { Text(stringResource(mode.label)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        InfoCard(title = stringResource(R.string.legacy_entry_title)) {
            Text(
                text = stringResource(R.string.legacy_entry_note),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onOpenLegacy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.legacy_open))
            }
        }
    }
}

@Composable
private fun PageTitle(title: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall)
}

@Composable
private fun PageColumn(content: @Composable () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

private val MuslimLightColors = lightColorScheme(
    primary = Color(0xFF176B52),
    onPrimary = Color.White,
    secondary = Color(0xFF927321),
    background = Color(0xFFF6F7F2),
    surface = Color.White,
    onSurface = Color(0xFF1E2924)
)

private val MuslimDarkColors = darkColorScheme(
    primary = Color(0xFF8BD4B2),
    onPrimary = Color(0xFF063A29),
    secondary = Color(0xFFE6C875),
    background = Color(0xFF111A16),
    surface = Color(0xFF1B2721),
    onSurface = Color(0xFFE4EAE5)
)
