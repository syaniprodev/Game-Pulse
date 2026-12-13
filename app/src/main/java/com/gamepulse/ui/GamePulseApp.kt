package com.gamepulse.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gamepulse.core.notification.ReminderScheduler
import com.gamepulse.core.security.KeystoreSecretCodec
import com.gamepulse.core.time.Clock
import com.gamepulse.core.time.formatDuration
import com.gamepulse.core.validation.ManualEntryError
import com.gamepulse.core.validation.ManualEntryResult
import com.gamepulse.core.validation.ManualEntryValidator
import com.gamepulse.data.GAME_NAMES
import com.gamepulse.data.SavedSettings
import com.gamepulse.data.SettingsRepository
import com.gamepulse.data.backup.BackupRepository
import com.gamepulse.data.backup.BackupRestoreResult
import com.gamepulse.data.importer.COC_EXPORT_SOURCE_ID
import com.gamepulse.data.importer.CocDataCatalog
import com.gamepulse.data.importer.CocExportParser
import com.gamepulse.data.importer.CocExportPreview
import com.gamepulse.data.importer.CocImportError
import com.gamepulse.data.importer.CocParseResult
import com.gamepulse.data.importer.incompatibleCategory
import com.gamepulse.data.importer.suggestedVillage
import com.gamepulse.data.importer.toUpgradeTimers
import com.gamepulse.data.local.GamePulseDatabaseProvider
import com.gamepulse.data.ocr.MlKitOcrEngine
import com.gamepulse.data.ocr.OcrEngine
import com.gamepulse.data.ocr.OcrResult
import com.gamepulse.data.ocr.ScreenshotParseResult
import com.gamepulse.data.ocr.ScreenshotValueParser
import com.gamepulse.data.provider.ManualResourceProvider
import com.gamepulse.data.provider.ScreenshotResourceProvider
import com.gamepulse.data.remote.hoyolab.HoYoLabClient
import com.gamepulse.data.remote.hoyolab.HoYoLabCredentialStore
import com.gamepulse.data.remote.hoyolab.HoYoLabCredentials
import com.gamepulse.data.remote.hoyolab.HoYoLabError
import com.gamepulse.data.remote.hoyolab.HoYoLabResourceProvider
import com.gamepulse.data.remote.hoyolab.HoYoLabResult
import com.gamepulse.data.remote.hoyolab.HoYoLabServer
import com.gamepulse.data.remote.hoyolab.HttpUrlConnectionTransport
import com.gamepulse.data.remote.wuwa.HttpUrlConnectionWuwaTransport
import com.gamepulse.data.remote.wuwa.WuwaCredentialStore
import com.gamepulse.data.remote.wuwa.WuwaError
import com.gamepulse.data.remote.wuwa.WuwaLauncherClient
import com.gamepulse.data.remote.wuwa.WuwaLauncherCredentials
import com.gamepulse.data.remote.wuwa.WuwaLauncherResourceProvider
import com.gamepulse.data.remote.wuwa.WuwaRegion
import com.gamepulse.data.remote.wuwa.WuwaResult
import com.gamepulse.data.repository.RoomResourceRepository
import com.gamepulse.data.repository.RoomUpgradeTimerRepository
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.GameMechanics
import com.gamepulse.domain.model.ProviderAvailability
import com.gamepulse.domain.model.ProviderClassification
import com.gamepulse.domain.model.ProviderStatus
import com.gamepulse.domain.model.ProviderStatusCatalog
import com.gamepulse.domain.model.ResourceConfig
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.model.requiredVillage
import com.gamepulse.domain.regeneration.RegenerationCalculator
import com.gamepulse.domain.reminder.ReminderPlanner
import com.gamepulse.domain.sync.SourceFreshness
import com.gamepulse.domain.timer.UpgradeTimerEngine
import com.gamepulse.domain.timer.UpgradeTimerState
import com.gamepulse.ui.theme.gamePulseColorScheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppTab(val label: String, val glyph: String) {
    HOME("Home", "⌂"),
    GENSHIN("Genshin", "✦"),
    WUWA("WuWa", "〰"),
    CLASH("Clash", "♜"),
    SETTINGS("Settings", "⚙")
}

private enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

private enum class GlassMode(val title: String, val subtitle: String) {
    MINIMAL("Minimal", "Clean, blur/glow sangat tipis"),
    BALANCE("Balance", "Glass, gradient, dan glow seimbang"),
    FULL("Full", "Transparansi dan ambient glow lebih kuat")
}

private data class GameAccent(val primary: Color, val secondary: Color)

private val defaultAccents = mapOf(
    "Genshin" to GameAccent(Color(0xFFE8B65C), Color(0xFFD88C42)),
    "WuWa" to GameAccent(Color(0xFF4FD0C3), Color(0xFF568BEF)),
    "Clash" to GameAccent(Color(0xFF77CB72), Color(0xFFE9B44E))
)

@Composable
fun GamePulseApp() {
    val context = LocalContext.current
    val repository = remember(context) { SettingsRepository(context) }
    val database = remember(context) { GamePulseDatabaseProvider.get(context) }
    val resourceRepository = remember(database) { RoomResourceRepository(database.resourceSnapshotDao()) }
    val manualProvider = remember(resourceRepository) { ManualResourceProvider(resourceRepository) }
    val screenshotProvider = remember(resourceRepository) { ScreenshotResourceProvider(resourceRepository) }
    val hoYoLabStore = remember(context) { HoYoLabCredentialStore(context, KeystoreSecretCodec()) }
    val hoYoLabProvider = remember(resourceRepository) {
        HoYoLabResourceProvider(HoYoLabClient(HttpUrlConnectionTransport()), resourceRepository)
    }
    val hoYoLabDependencies = remember(hoYoLabStore, hoYoLabProvider) {
        HoYoLabDependencies(hoYoLabStore, hoYoLabProvider)
    }
    val wuwaStore = remember(context) { WuwaCredentialStore(context, KeystoreSecretCodec()) }
    val wuwaProvider = remember(resourceRepository) {
        WuwaLauncherResourceProvider(WuwaLauncherClient(HttpUrlConnectionWuwaTransport()), resourceRepository)
    }
    val wuwaDependencies = remember(wuwaStore, wuwaProvider) {
        WuwaDependencies(wuwaStore, wuwaProvider)
    }
    val ocrEngine = remember(context) { MlKitOcrEngine(context) }
    val timerRepository = remember(database) { RoomUpgradeTimerRepository(database.upgradeTimerDao()) }
    val backupRepository = remember(context, database, repository) { BackupRepository(context, database, repository) }
    val snapshotsFlow = remember(resourceRepository) { resourceRepository.observeAll() }
    val timersFlow = remember(timerRepository) { timerRepository.observeAll() }
    val snapshots by snapshotsFlow.collectAsState(initial = emptyList())
    val upgradeTimers by timersFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val reminderScheduler = remember(context) { ReminderScheduler(context) }
    LaunchedEffect(reminderScheduler, snapshotsFlow, timersFlow) {
        combine(snapshotsFlow, timersFlow) { resourceSnapshots, upgradeTimersList ->
            resourceSnapshots to upgradeTimersList
        }.collect { (resourceSnapshots, upgradeTimersList) ->
            withContext(Dispatchers.IO) {
                reminderScheduler.reschedule(
                    ReminderPlanner.plan(resourceSnapshots, upgradeTimersList, Instant.now())
                )
            }
        }
    }
    val saved by repository.settings.collectAsState(initial = SavedSettings())
    var selectedTabName by rememberSaveable { mutableStateOf(AppTab.HOME.name) }
    val glassMode = GlassMode.entries.find { it.name == saved.glassMode } ?: GlassMode.BALANCE
    val themeMode = ThemeMode.entries.find { it.name == saved.themeMode } ?: ThemeMode.DARK
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    var clashVillage by rememberSaveable { mutableStateOf("Home Village") }
    val accentMap = remember(saved.accents) {
        defaultAccents.mapValues { (game, default) ->
            saved.accents[game]?.let { custom ->
                GameAccent(
                    custom.primary.toComposeColor() ?: default.primary,
                    custom.secondary.toComposeColor() ?: default.secondary
                )
            } ?: default
        }
    }
    val selectedTab = AppTab.valueOf(selectedTabName)

    MaterialTheme(colorScheme = gamePulseColorScheme(darkTheme)) {
        val bg = if (darkTheme) Color(0xFF080D18) else Color(0xFFF0F4FB)
        val textColor = if (darkTheme) Color(0xFFF4F7FF) else Color(0xFF111B2C)
        val subColor = if (darkTheme) Color(0xFF9EABC2) else Color(0xFF5F6C82)
        Box(Modifier.fillMaxSize().background(bg)) {
            AmbientBackground(darkTheme = darkTheme, mode = glassMode)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 96.dp)
            ) {
                AppHeader(textColor = textColor, subColor = subColor)
                Spacer(Modifier.height(14.dp))
                AnimatedContent(
                    targetState = selectedTab,
                    label = "main-tab-transition",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(glassMode, accentMap, textColor, subColor) {
                            selectedTabName = it.name
                        }
                        AppTab.GENSHIN -> ResourceDetailScreen(
                            config = GameMechanics.GenshinResin,
                            snapshot = snapshots.firstOrNull {
                                it.game == Game.GENSHIN && it.resourceType == ResourceType.ORIGINAL_RESIN
                            },
                            title = "Genshin Impact",
                            subtitle = "Original Resin",
                            rate = "+1 Resin setiap 8 menit",
                            providers = ProviderStatusCatalog.forGame(Game.GENSHIN),
                            accent = accentMap.getValue("Genshin"),
                            glassMode = glassMode,
                            textColor = textColor,
                            subColor = subColor,
                            onSaveValue = { value ->
                                manualProvider.save(GameMechanics.GenshinResin, value)
                            },
                            onSaveScreenshotValue = { value ->
                                screenshotProvider.save(GameMechanics.GenshinResin, value)
                            },
                            hoYoLab = hoYoLabDependencies,
                            ocrEngine = ocrEngine
                        )
                        AppTab.WUWA -> ResourceDetailScreen(
                            config = GameMechanics.WuwaWaveplate,
                            snapshot = snapshots.firstOrNull {
                                it.game == Game.WUTHERING_WAVES && it.resourceType == ResourceType.WAVEPLATE
                            },
                            title = "Wuthering Waves",
                            subtitle = "Waveplate",
                            rate = "+1 Waveplate setiap 6 menit",
                            extra = "Waveplate Crystal dari launcher belum disimpan: cap dan mekanismenya belum terverifikasi.",
                            providers = ProviderStatusCatalog.forGame(Game.WUTHERING_WAVES),
                            accent = accentMap.getValue("WuWa"),
                            glassMode = glassMode,
                            textColor = textColor,
                            subColor = subColor,
                            wuwa = wuwaDependencies,
                            onSaveValue = { value ->
                                manualProvider.save(GameMechanics.WuwaWaveplate, value)
                            },
                            onSaveScreenshotValue = { value ->
                                screenshotProvider.save(GameMechanics.WuwaWaveplate, value)
                            },
                            ocrEngine = ocrEngine
                        )
                        AppTab.CLASH -> ClashScreen(
                            village = clashVillage,
                            onVillageChange = { clashVillage = it },
                            timers = upgradeTimers,
                            onSaveTimer = { timerRepository.save(it) },
                            onDeleteTimer = { timerRepository.delete(it) },
                            onReplaceImported = { timers -> timerRepository.replaceBySource(COC_EXPORT_SOURCE_ID, timers) },
                            onCorrectTimer = { id, finishAt, updatedAt ->
                                timerRepository.updateFinishAt(id, finishAt, updatedAt)
                            },
                            accent = accentMap.getValue("Clash"),
                            glassMode = glassMode,
                            textColor = textColor,
                            subColor = subColor
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            glassMode = glassMode,
                            onGlassMode = { scope.launch { repository.setGlassMode(it.name) } },
                            themeMode = themeMode,
                            onThemeMode = { scope.launch { repository.setThemeMode(it.name) } },
                            accents = accentMap,
                            onAccentChange = { game, value ->
                                scope.launch { repository.setAccent(game, value.primary.toHex(), value.secondary.toHex()) }
                            },
                            onExportBackup = { uri -> backupRepository.export(uri) },
                            onRestoreBackup = { uri -> backupRepository.restore(uri) },
                            textColor = textColor,
                            subColor = subColor
                        )
                    }
                }
            }
            MorphingPillNavigation(
                selected = selectedTab,
                darkTheme = darkTheme,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp)
            ) { selectedTabName = it.name }
        }
    }
}

@Composable
private fun AmbientBackground(darkTheme: Boolean, mode: GlassMode) {
    if (mode == GlassMode.MINIMAL) return
    val alpha = when (mode) {
        GlassMode.MINIMAL -> 0f
        GlassMode.BALANCE -> if (darkTheme) 0.16f else 0.28f
        GlassMode.FULL -> if (darkTheme) 0.27f else 0.38f
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .size(300.dp)
                .align(Alignment.TopStart)
                .offsetCompat(x = (-115).dp, y = (-90).dp)
                .blur(if (mode == GlassMode.FULL) 74.dp else 56.dp)
                .background(Color(0xFF347DFF).copy(alpha = alpha), CircleShape)
        )
        Box(
            Modifier
                .size(320.dp)
                .align(Alignment.TopEnd)
                .offsetCompat(x = 120.dp, y = 140.dp)
                .blur(if (mode == GlassMode.FULL) 84.dp else 62.dp)
                .background(Color(0xFFB36BFF).copy(alpha = alpha * 0.82f), CircleShape)
        )
        Box(
            Modifier
                .size(300.dp)
                .align(Alignment.BottomCenter)
                .offsetCompat(x = 0.dp, y = 160.dp)
                .blur(if (mode == GlassMode.FULL) 88.dp else 64.dp)
                .background(Color(0xFF36CFA7).copy(alpha = alpha * 0.78f), CircleShape)
        )
    }
}

private fun Modifier.offsetCompat(x: Dp, y: Dp): Modifier = this.offset(x = x, y = y)

@Composable
private fun AppHeader(textColor: Color, subColor: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("GamePulse", color = textColor, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)
            Text("Your game activity, in one place", color = subColor, fontSize = 12.sp)
        }
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("◉", color = textColor, fontSize = 20.sp)
        }
    }
}

@Composable
private fun MorphingPillNavigation(
    selected: AppTab,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (AppTab) -> Unit
) {
    val fill = if (darkTheme) Color(0xE619263B) else Color(0xEAFBFCFF)
    val border = if (darkTheme) Color.White.copy(alpha = 0.16f) else Color(0xFFB8C5D9)
    Surface(
        modifier = modifier.shadow(22.dp, CircleShape),
        color = fill,
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, border)
    ) {
        Row(
            Modifier.padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val active = selected == tab
                val width by animateDpAsState(
                    targetValue = if (active) 104.dp else 48.dp,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "nav-width-${tab.name}"
                )
                val activeColor = if (darkTheme) Color.White else Color(0xFF16243A)
                val inactiveColor = if (darkTheme) Color(0xFFB5C2D8) else Color(0xFF6C7890)
                Row(
                    modifier = Modifier
                        .width(width)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(if (active) Color(0xFF477FD4).copy(alpha = if (darkTheme) 0.36f else 0.17f) else Color.Transparent)
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) })
                        .semantics { contentDescription = tab.label }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        tab.glyph,
                        modifier = Modifier.clearAndSetSemantics { },
                        color = if (active) activeColor else inactiveColor,
                        fontSize = 19.sp
                    )
                    if (active) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tab.label,
                            modifier = Modifier.clearAndSetSemantics { },
                            color = activeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    glassMode: GlassMode,
    accents: Map<String, GameAccent>,
    textColor: Color,
    subColor: Color,
    onNavigate: (AppTab) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column {
                Text("Overview", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Ringkasan resource dan progres game", color = subColor, fontSize = 12.sp)
            }
        }
        item {
            ResourceCard(
                title = "Genshin Impact",
                subtitle = "Original Resin",
                current = 145,
                maximum = 200,
                fullIn = "07:20:00",
                accent = accents.getValue("Genshin"),
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                onClick = { onNavigate(AppTab.GENSHIN) }
            )
        }
        item {
            ResourceCard(
                title = "Wuthering Waves",
                subtitle = "Waveplate",
                current = 180,
                maximum = 240,
                fullIn = "06:00:00",
                accent = accents.getValue("WuWa"),
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                footer = "Waveplate Crystal · data belum disambungkan",
                onClick = { onNavigate(AppTab.WUWA) }
            )
        }
        item {
            GlassCard(glassMode, accents.getValue("Clash"), Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Clash of Clans", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Village upgrade overview", color = subColor, fontSize = 11.sp)
                    }
                    DemoBadge()
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallMetric("3", "Active", accents.getValue("Clash").primary, Modifier.weight(1f))
                    SmallMetric("2", "Available", textColor, Modifier.weight(1f))
                    SmallMetric("05:32", "Next finish", textColor, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { onNavigate(AppTab.CLASH) }) { Text("Open Clash monitor  →") }
            }
        }
        item {
            Text("Preview data only. API sync, imports, and live timers are not connected yet.", color = subColor, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ResourceCard(
    title: String,
    subtitle: String,
    current: Int,
    maximum: Int,
    fullIn: String,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    footer: String = "",
    onClick: () -> Unit
) {
    GlassCard(glassMode, accent, Modifier.fillMaxWidth().clickable(role = Role.Button) { onClick() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, color = subColor, fontSize = 11.sp)
            }
            DemoBadge()
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ResourceRing(current.toFloat() / maximum, current.toString(), "/ $maximum", accent, textColor)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(fullIn, color = textColor, fontSize = 27.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp)
                Text("estimated until full", color = subColor, fontSize = 11.sp)
                Spacer(Modifier.height(7.dp))
                Text("${maximum - current} remaining", color = accent.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (footer.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(footer, color = subColor, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ResourceDetailScreen(
    config: ResourceConfig,
    snapshot: ResourceSnapshot?,
    title: String,
    subtitle: String,
    rate: String,
    providers: List<ProviderStatus>,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    extra: String = "",
    hoYoLab: HoYoLabDependencies? = null,
    wuwa: WuwaDependencies? = null,
    ocrEngine: OcrEngine? = null,
    onSaveScreenshotValue: suspend (Int) -> Result<Unit>,
    onSaveValue: suspend (Int) -> Result<Unit>
) {
    val now = rememberNowTicker()
    val state = snapshot?.let { RegenerationCalculator(Clock { now }).stateAt(it, now) }
    val effectiveStatus = snapshot?.let { SourceFreshness.effectiveStatus(it, now) }
    val scope = rememberCoroutineScope()
    var valueText by rememberSaveable(config.game.name, config.resourceType.name) { mutableStateOf("") }
    var inputError by remember { mutableStateOf<ManualEntryError?>(null) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    val errorText = inputError?.toMessage()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column {
                Text(title, color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Resource monitor", color = subColor, fontSize = 12.sp)
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (snapshot == null) {
                        StatusBadge("BELUM ADA DATA", subColor)
                    } else {
                        StatusBadge(effectiveStatus?.name ?: snapshot.syncStatus.name, accent.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                ResourceRing(
                    progress = state?.progress ?: 0f,
                    value = state?.currentValue?.toString() ?: "–",
                    suffix = "/ ${config.maximum}",
                    accent = accent,
                    textColor = textColor,
                    size = 150.dp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(12.dp))
                Text(subtitle, color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(rate, color = subColor, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Text(
                    state?.let { formatDuration(it.secondsToFull) } ?: "--:--:--",
                    color = accent.primary,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light
                )
                Text("Estimated time until full", color = subColor, fontSize = 11.sp)
                if (snapshot != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Sumber: ${snapshot.sourceId} · diamati ${formatTimestamp(snapshot.observedAt)} · umur data ${formatDuration(SourceFreshness.age(snapshot, now).seconds)}",
                        color = subColor,
                        fontSize = 10.sp
                    )
                    Text(
                        "Nilai dihitung dari timestamp absolut, bukan counter yang dikurangi.",
                        color = subColor,
                        fontSize = 10.sp
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Belum ada data tersimpan. Masukkan nilai manual di bawah.",
                        color = subColor,
                        fontSize = 11.sp
                    )
                }
                if (extra.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(extra, color = subColor, fontSize = 11.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text("Status provider", color = textColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                providers.forEach { provider ->
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            provider.displayName,
                            color = textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(
                            provider.availability.toLabel(),
                            if (provider.availability == ProviderAvailability.AVAILABLE) accent.primary else subColor
                        )
                    }
                    Text(
                        "${provider.classification.toLabel()} · ${provider.detail}",
                        color = subColor,
                        fontSize = 10.sp
                    )
                }
            }
        }
        hoYoLab?.let { dependencies ->
            item {
                HoYoLabSyncCard(
                    store = dependencies.store,
                    provider = dependencies.provider,
                    accent = accent,
                    glassMode = glassMode,
                    textColor = textColor,
                    subColor = subColor
                )
            }
        }
        wuwa?.let { dependencies ->
            item {
                WuwaSyncCard(
                    store = dependencies.store,
                    provider = dependencies.provider,
                    accent = accent,
                    glassMode = glassMode,
                    textColor = textColor,
                    subColor = subColor
                )
            }
        }
        ocrEngine?.let { engine ->
            item {
                ScreenshotImportCard(
                    config = config,
                    ocrEngine = engine,
                    accent = accent,
                    glassMode = glassMode,
                    textColor = textColor,
                    subColor = subColor,
                    onSaveValue = onSaveScreenshotValue
                )
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Manual input", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "Data disimpan lokal dan bertahan setelah aplikasi ditutup.",
                    color = subColor,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it.filter(Char::isDigit).take(4)
                        inputError = null
                        saveMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Current $subtitle (0–${config.maximum})") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = if (errorText == null) null else {
                        { Text(errorText) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Tersimpan otomatis setelah ditekan Simpan.",
                        color = subColor,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            when (val parsed = ManualEntryValidator.resourceValue(valueText, config.maximum)) {
                                is ManualEntryResult.Invalid -> inputError = parsed.error
                                is ManualEntryResult.Valid -> scope.launch {
                                    val result = onSaveValue(parsed.value)
                                    saveMessage = result.fold(
                                        onSuccess = { "Nilai tersimpan." },
                                        onFailure = { it.message ?: "Gagal menyimpan nilai." }
                                    )
                                    if (result.isSuccess) valueText = ""
                                }
                            }
                        },
                        enabled = valueText.isNotBlank()
                    ) { Text("Simpan") }
                }
                saveMessage?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = subColor, fontSize = 11.sp)
                }
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Notification thresholds", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("80% · 90% · 100%", color = subColor, fontSize = 12.sp)
                Text(
                    "Pengingat dijadwalkan dari data tersimpan. Atur izin notifikasi dan alarm presisi di Settings.",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun ClashScreen(
    village: String,
    onVillageChange: (String) -> Unit,
    timers: List<UpgradeTimer>,
    onSaveTimer: suspend (UpgradeTimer) -> Result<Long>,
    onDeleteTimer: suspend (Long) -> Result<Unit>,
    onReplaceImported: suspend (List<UpgradeTimer>) -> Result<Unit>,
    onCorrectTimer: suspend (Long, Instant, Instant) -> Result<Unit>,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val now = rememberNowTicker()
    val engine = UpgradeTimerEngine(Clock { now })
    val villageType = if (village == "Home Village") VillageType.HOME_VILLAGE else VillageType.BUILDER_BASE
    val categories = remember(villageType) {
        if (villageType == VillageType.HOME_VILLAGE) {
            listOf(UpgradeCategory.BUILDER, UpgradeCategory.LABORATORY, UpgradeCategory.PET_HOUSE)
        } else {
            listOf(UpgradeCategory.MASTER_BUILDER, UpgradeCategory.STAR_LABORATORY)
        }
    }
    var selectedCategory by rememberSaveable(village) { mutableStateOf(categories.first().name) }
    var itemName by rememberSaveable(village) { mutableStateOf("") }
    var minutesText by rememberSaveable(village) { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var formMessage by remember { mutableStateOf<String?>(null) }
    var correctingTimer by remember { mutableStateOf<UpgradeTimer?>(null) }
    val scope = rememberCoroutineScope()
    val villageTimers = timers.filter { it.villageType == villageType }.sortedBy { it.finishAt }

    correctingTimer?.let { timer ->
        TimerCorrectionDialog(
            timer = timer,
            onDismiss = { correctingTimer = null },
            onSave = { minutes ->
                val now = Instant.now()
                onCorrectTimer(timer.id, now.plusSeconds(minutes * 60L), now)
            }
        )
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column {
                Text("Clash of Clans", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Upgrade progress monitor", color = subColor, fontSize = 12.sp)
            }
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home Village", "Builder Base").forEach { option ->
                        val active = village == option
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(if (active) accent.primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.045f))
                                .border(1.dp, if (active) accent.primary.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f), CircleShape)
                                .selectable(selected = active, role = Role.RadioButton, onClick = { onVillageChange(option) }),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(option, color = textColor, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$village · active upgrades", color = textColor, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusBadge("${villageTimers.size} TIMER", accent.primary)
            }
        }
        if (villageTimers.isEmpty()) {
            item {
                GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                    Text("Belum ada timer tersimpan.", color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        "Tambahkan upgrade manual di bawah. Timer dihitung dari finishAt absolut.",
                        color = subColor,
                        fontSize = 11.sp
                    )
                }
            }
        }
        items(villageTimers, key = { it.id }) { timer ->
            UpgradeTimerCard(
                timer = timer,
                state = engine.stateAt(timer, now),
                accent = accent,
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                onCorrect = { correctingTimer = timer },
                onDelete = {
                    scope.launch {
                        val result = onDeleteTimer(timer.id)
                        if (result.isFailure) {
                            formError = result.exceptionOrNull()?.message ?: "Gagal menghapus timer."
                        }
                    }
                }
            )
        }
        item {
            GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
                Text("Manual timer", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "Catat upgrade yang sedang berjalan. Data disimpan lokal.",
                    color = subColor,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = itemName,
                    onValueChange = {
                        itemName = it
                        formError = null
                        formMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Item / upgrade name") },
                    singleLine = true,
                    isError = formError != null && itemName.isBlank()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    categories.forEach { category ->
                        val active = selectedCategory == category.name
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(if (active) accent.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.045f))
                                .border(1.dp, if (active) accent.primary.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.10f), CircleShape)
                                .selectable(selected = active, role = Role.RadioButton, onClick = { selectedCategory = category.name }),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                category.toLabel(),
                                color = textColor,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = {
                        minutesText = it.filter(Char::isDigit).take(5)
                        formError = null
                        formMessage = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Finish in (minutes, 1–${ManualEntryValidator.MAX_TIMER_MINUTES})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                formError?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                }
                formMessage?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = subColor, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Mulai dihitung dari sekarang.",
                        color = subColor,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val name = ManualEntryValidator.itemName(itemName)
                            val minutes = ManualEntryValidator.timerMinutes(minutesText)
                            formError = when {
                                name is ManualEntryResult.Invalid -> name.error.toMessage()
                                minutes is ManualEntryResult.Invalid -> minutes.error.toMessage()
                                else -> null
                            }
                            if (name is ManualEntryResult.Valid && minutes is ManualEntryResult.Valid) {
                                val enteredAt = Instant.now()
                                val category = categories.firstOrNull { it.name == selectedCategory } ?: categories.first()
                                val timer = UpgradeTimer(
                                    villageType = villageType,
                                    category = category,
                                    itemName = name.value,
                                    startedAt = enteredAt,
                                    finishAt = enteredAt.plusSeconds(minutes.value * 60L),
                                    updatedAt = enteredAt,
                                    sourceId = "manual",
                                    confidence = TimerConfidence.HIGH
                                )
                                scope.launch {
                                    val result = onSaveTimer(timer)
                                    result.fold(
                                        onSuccess = {
                                            itemName = ""
                                            minutesText = ""
                                            formMessage = "Timer tersimpan."
                                        },
                                        onFailure = { formError = it.message ?: "Gagal menyimpan timer." }
                                    )
                                }
                            }
                        },
                        enabled = itemName.isNotBlank() && minutesText.isNotBlank()
                    ) { Text("Tambah") }
                }
            }
        }
        item {
            CocImportCard(
                accent = accent,
                glassMode = glassMode,
                textColor = textColor,
                subColor = subColor,
                onApply = onReplaceImported
            )
        }
    }
}

@Composable
private fun UpgradeTimerCard(
    timer: UpgradeTimer,
    state: UpgradeTimerState,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onCorrect: () -> Unit,
    onDelete: () -> Unit
) {
    val remaining = when (state) {
        is UpgradeTimerState.Active -> formatDuration(state.remaining.seconds)
        is UpgradeTimerState.Completed -> "Selesai"
        is UpgradeTimerState.Invalid -> "Tidak valid"
    }
    val progress = when (state) {
        is UpgradeTimerState.Active -> state.progress ?: 0f
        is UpgradeTimerState.Completed -> 1f
        is UpgradeTimerState.Invalid -> 0f
    }
    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(timer.category.toLabel(), color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(timer.itemName, color = subColor, fontSize = 11.sp)
            }
            Text(remaining, color = accent.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "upgrade-progress-${timer.id}")
        Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(textColor.copy(alpha = 0.09f))) {
            Box(Modifier.fillMaxWidth(animated).height(7.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(accent.primary, accent.secondary))))
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Selesai ${formatTimestamp(timer.finishAt)} · ${timer.sourceId}",
                color = subColor,
                fontSize = 9.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCorrect) { Text("Koreksi") }
            TextButton(onClick = onDelete) { Text("Hapus") }
        }
    }
}

@Composable
private fun CocImportCard(
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onApply: suspend (List<UpgradeTimer>) -> Result<Unit>
) {
    val parser = remember { CocExportParser() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var json by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<CocExportPreview?>(null) }
    var sectionVillages by remember { mutableStateOf<Map<String, VillageType>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var applying by remember { mutableStateOf(false) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching { readExportText(context, uri) }.getOrNull()
                }
                if (text == null) {
                    error = "Gagal membaca file export."
                } else {
                    json = text
                    preview = null
                    sectionVillages = emptyMap()
                    error = null
                    status = null
                }
            }
        }
    }

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("Data import", color = textColor, fontWeight = FontWeight.Bold)
        Text(
            "Tempel JSON export dari Settings -> More Settings -> Data Export. Pilih desa untuk setiap bagian yang punya timer. Re-import mengganti timer hasil import, bukan timer manual.",
            color = subColor,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = json,
            onValueChange = {
                json = it
                preview = null
                sectionVillages = emptyMap()
                error = null
                status = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("JSON export") },
            minLines = 4,
            maxLines = 8
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Parser v${CocExportParser.PARSER_VERSION} · struktur diverifikasi sebelum disimpan",
                color = subColor,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { filePicker.launch(arrayOf("*/*")) }) { Text("Pilih file") }
            TextButton(
                onClick = {
                    when (val result = parser.parse(json)) {
                        is CocParseResult.Failure -> {
                            preview = null
                            error = result.error.toMessage()
                            status = null
                        }
                        is CocParseResult.Success -> {
                            preview = result.preview
                            sectionVillages = result.preview.sections
                                .mapNotNull { section ->
                                    section.suggestedVillage()?.let { section.key to it }
                                }
                                .toMap()
                            error = null
                            status = null
                        }
                    }
                },
                enabled = json.isNotBlank()
            ) { Text("Preview") }
        }
        preview?.let { current ->
            Spacer(Modifier.height(4.dp))
            Text(
                "${current.sections.sumOf { it.entries.size }} timer aktif · ${current.ignoredEntries} entri tanpa timer",
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                current.exportedAt?.let { "Export: ${formatTimestamp(it)} · timer dihitung dari timestamp export" }
                    ?: "Timestamp export tidak ada; timer dihitung dari waktu import.",
                color = subColor,
                fontSize = 10.sp
            )
            if (current.unknownEntryKeys.isNotEmpty()) {
                Text(
                    "Field tambahan diabaikan: ${current.unknownEntryKeys.joinToString()}",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
            if (current.sections.isEmpty()) {
                Text(
                    "Tidak ada timer aktif. Import akan menghapus timer hasil import sebelumnya.",
                    color = subColor,
                    fontSize = 10.sp
                )
            }
            current.sections.forEach { section ->
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.045f))
                        .padding(10.dp)
                ) {
                    Text(section.key, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("${section.entries.size} timer", color = subColor, fontSize = 10.sp)
                    Text(
                        section.entries.take(3).joinToString { entry ->
                            CocDataCatalog.item(entry.dataId)?.name ?: "Data #${entry.dataId}"
                        } + if (section.entries.size > 3) " +${section.entries.size - 3}" else "",
                        color = subColor,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        VillageType.entries.forEach { option ->
                            val active = sectionVillages[section.key] == option
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(if (active) accent.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.045f))
                                    .border(1.dp, if (active) accent.primary.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.10f), CircleShape)
                                    .selectable(
                                        selected = active,
                                        role = Role.RadioButton,
                                        onClick = {
                                            sectionVillages = sectionVillages + (section.key to option)
                                            error = null
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    option.toVillageLabel(),
                                    color = textColor,
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val missingVillage = current.sections.any { sectionVillages[it.key] == null }
                    val incompatible = current.sections.firstNotNullOfOrNull { section ->
                        val village = sectionVillages[section.key] ?: return@firstNotNullOfOrNull null
                        section.incompatibleCategory(village)?.let { section to it }
                    }
                    if (missingVillage) {
                        error = "Pilih Home Village atau Builder Base untuk setiap bagian timer."
                    } else if (incompatible != null) {
                        val (section, category) = incompatible
                        error = "Bagian ${section.key}: ${category.toLabel()} hanya ada di ${category.requiredVillage()?.toVillageLabel()}."
                    } else {
                        try {
                            val now = Instant.now()
                            val timers = current.sections.flatMap { section ->
                                section.toUpgradeTimers(
                                    villageType = sectionVillages.getValue(section.key),
                                    importedAt = now,
                                    exportedAt = current.exportedAt
                                )
                            }
                            applying = true
                            scope.launch {
                                onApply(timers).fold(
                                    onSuccess = {
                                        status = if (timers.isEmpty()) {
                                            "Tidak ada timer aktif. Timer hasil import lama dihapus."
                                        } else {
                                            "${timers.size} timer Clash diimport."
                                        }
                                        json = ""
                                        preview = null
                                        sectionVillages = emptyMap()
                                        error = null
                                    },
                                    onFailure = { error = it.message ?: "Gagal menyimpan hasil import." }
                                )
                                applying = false
                            }
                        } catch (e: RuntimeException) {
                            applying = false
                            error = e.message ?: "Data timer tidak valid."
                        }
                    }
                },
                enabled = !applying
            ) { Text(if (applying) "Menyimpan..." else "Terapkan import") }
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        }
        status?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
    }
}

private fun readExportText(context: Context, uri: Uri): String {
    val stream = checkNotNull(context.contentResolver.openInputStream(uri)) { "File tidak bisa dibuka." }
    return stream.bufferedReader().use { reader ->
        val out = StringBuilder()
        val buffer = CharArray(8192)
        while (out.length <= CocExportParser.DEFAULT_MAX_CHARS) {
            val read = reader.read(buffer)
            if (read < 0) break
            out.append(buffer, 0, read)
        }
        out.toString()
    }
}

@Composable
private fun TimerCorrectionDialog(
    timer: UpgradeTimer,
    onDismiss: () -> Unit,
    onSave: suspend (Int) -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var minutesText by rememberSaveable(timer.id) { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Koreksi timer") },
        text = {
            Column {
                Text(timer.itemName, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = {
                        minutesText = it.filter(Char::isDigit).take(5)
                        error = null
                    },
                    label = { Text("Sisa waktu (menit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                error?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when (val parsed = ManualEntryValidator.timerMinutes(minutesText)) {
                        is ManualEntryResult.Invalid -> error = parsed.error.toMessage()
                        is ManualEntryResult.Valid -> {
                            saving = true
                            scope.launch {
                                onSave(parsed.value).fold(
                                    onSuccess = { onDismiss() },
                                    onFailure = { error = it.message ?: "Gagal mengoreksi timer." }
                                )
                                saving = false
                            }
                        }
                    }
                },
                enabled = !saving
            ) { Text(if (saving) "Menyimpan..." else "Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Batal") }
        }
    )
}

@Composable
private fun rememberNowTicker(): Instant {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = Instant.now()
        }
    }
    return now
}

private val timestampFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale.getDefault()).withZone(ZoneId.systemDefault())

private fun formatTimestamp(instant: Instant): String = timestampFormatter.format(instant)

private fun VillageType.toVillageLabel(): String = when (this) {
    VillageType.HOME_VILLAGE -> "Home Village"
    VillageType.BUILDER_BASE -> "Builder Base"
}

private fun CocImportError.toMessage(): String = when (this) {
    CocImportError.InvalidJson -> "JSON tidak valid. Tempel seluruh isi export."
    CocImportError.EmptyDocument -> "Tempel data export terlebih dahulu."
    CocImportError.NoEntries -> "Tidak ada entri data/lvl/cnt/timer yang dikenali."
    CocImportError.TooManyEntries -> "Export terlalu besar untuk diproses."
    CocImportError.TooLarge -> "File export melebihi batas ukuran parser."
    CocImportError.TooDeep -> "Struktur export terlalu dalam."
    is CocImportError.InvalidEntry -> "Entri $path · field $field: $reason."
}

private fun ManualEntryError.toMessage(): String = when (this) {
    ManualEntryError.Blank -> "Isi nilai terlebih dahulu."
    ManualEntryError.NotANumber -> "Masukkan angka bulat."
    is ManualEntryError.OutOfRange -> "Nilai harus antara $minimum dan $maximum."
}

private fun UpgradeCategory.toLabel(): String = when (this) {
    UpgradeCategory.BUILDER -> "Builder"
    UpgradeCategory.LABORATORY -> "Laboratory"
    UpgradeCategory.PET_HOUSE -> "Pet House"
    UpgradeCategory.MASTER_BUILDER -> "Master Builder"
    UpgradeCategory.STAR_LABORATORY -> "Star Laboratory"
    UpgradeCategory.OTHER -> "Other"
}

private fun ProviderClassification.toLabel(): String = when (this) {
    ProviderClassification.MANUAL -> "Manual"
    ProviderClassification.OFFICIAL -> "Official"
    ProviderClassification.COMMUNITY -> "Community"
    ProviderClassification.UNOFFICIAL -> "Unofficial"
    ProviderClassification.EXPERIMENTAL -> "Experimental"
    ProviderClassification.UNAVAILABLE -> "Unavailable"
}

private fun ProviderAvailability.toLabel(): String = when (this) {
    ProviderAvailability.AVAILABLE -> "TERSEDIA"
    ProviderAvailability.CREDENTIALS_REQUIRED -> "BUTUH KREDENSIAL"
    ProviderAvailability.UNAVAILABLE -> "TIDAK TERSEDIA"
}

@Composable
private fun StatusBadge(label: String, color: Color) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.48f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(label, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
    }
}

@Composable
private fun SettingsScreen(
    glassMode: GlassMode,
    onGlassMode: (GlassMode) -> Unit,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    accents: Map<String, GameAccent>,
    onAccentChange: (String, GameAccent) -> Unit,
    onExportBackup: suspend (Uri) -> Result<Unit>,
    onRestoreBackup: suspend (Uri) -> Result<BackupRestoreResult>,
    textColor: Color,
    subColor: Color
) {
    val scope = rememberCoroutineScope()
    var backupBusy by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            backupBusy = true
            backupMessage = null
            scope.launch {
                backupMessage = onExportBackup(uri).fold(
                    onSuccess = { "Backup tersimpan ke file yang dipilih." },
                    onFailure = { "Backup gagal: ${it.message ?: "tidak diketahui"}" }
                )
                backupBusy = false
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Column {
                Text("Settings", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Personalize your GamePulse", color = subColor, fontSize = 12.sp)
            }
        }
        item {
            GlassCard(glassMode, GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary), Modifier.fillMaxWidth()) {
                Text("Liquid Glass intensity", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Pilih kekuatan efek visual aplikasi", color = subColor, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                GlassMode.entries.forEach { option ->
                    val active = option == glassMode
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else Color.Transparent)
                            .selectable(selected = active, role = Role.RadioButton, onClick = { onGlassMode(option) })
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(option.title, color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(option.subtitle, color = subColor, fontSize = 10.sp)
                        }
                        if (active) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            GlassCard(glassMode, GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary), Modifier.fillMaxWidth()) {
                Text("Appearance", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Ikuti sistem atau pilih tema sendiri", color = subColor, fontSize = 10.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ThemeMode.entries.forEach { option ->
                        val active = option == themeMode
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.045f))
                                .border(1.dp, if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.10f), CircleShape)
                                .selectable(selected = active, role = Role.RadioButton, onClick = { onThemeMode(option) }),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(option.label, color = textColor, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        item {
            NotificationSettingsCard(glassMode, textColor, subColor)
        }
        item {
            GlassCard(glassMode, GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary), Modifier.fillMaxWidth()) {
                Text("Backup & restore", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Simpan data lokal ke file JSON atau pulihkan dari backup.", color = subColor, fontSize = 10.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { exportLauncher.launch("gamepulse-backup-${LocalDate.now()}.json") },
                        enabled = !backupBusy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Backup") }
                    TextButton(
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        enabled = !backupBusy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore") }
                }
                backupMessage?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = subColor, fontSize = 10.sp)
                }
            }
        }
        item {
            Column {
                Text("Game accent colors", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Adaptive per game. Kamu bisa mengganti warna primer dan sekunder.", color = subColor, fontSize = 11.sp)
            }
        }
        items(GAME_NAMES) { game ->
            AccentEditor(game, accents.getValue(game), glassMode, textColor, subColor) { value -> onAccentChange(game, value) }
        }
        item {
            GlassCard(glassMode, GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary), Modifier.fillMaxWidth()) {
                Text("Performance", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Lite Mode akan mengurangi ambient glow dan efek blur non-esensial. Pengaturan ini akan ditambahkan setelah profil visual stabil.", color = subColor, fontSize = 10.sp)
            }
        }
        item { Text("Preferences are saved automatically.", color = subColor, fontSize = 9.sp) }
    }
    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { if (!backupBusy) pendingRestore = null },
            title = { Text("Restore backup?") },
            text = { Text("Data backup digabungkan dengan data lokal. Snapshot dan timer dengan kunci sama ditimpa, dan pengaturan tampilan diganti.") },
            confirmButton = {
                TextButton(
                    enabled = !backupBusy,
                    onClick = {
                        pendingRestore = null
                        backupBusy = true
                        backupMessage = null
                        scope.launch {
                            backupMessage = onRestoreBackup(uri).fold(
                                onSuccess = { "Restore selesai: ${it.snapshots} snapshot, ${it.timers} timer." },
                                onFailure = { "Restore gagal: ${it.message ?: "tidak diketahui"}" }
                            )
                            backupBusy = false
                        }
                    }
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(enabled = !backupBusy, onClick = { pendingRestore = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun NotificationSettingsCard(
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val scheduler = remember(context) { ReminderScheduler(context) }
    var notificationsEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    var exactAllowed by remember { mutableStateOf(scheduler.canScheduleExactAlarms()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
                exactAllowed = scheduler.canScheduleExactAlarms()
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    GlassCard(
        glassMode,
        GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
        Modifier.fillMaxWidth()
    ) {
        Text("Notifications", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Pengingat resource 80% · 90% · 100% dan upgrade selesai.",
            color = subColor,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (notificationsEnabled) "Izin notifikasi aktif." else "Izin notifikasi belum diberikan.",
            color = textColor,
            fontSize = 12.sp
        )
        if (!notificationsEnabled) {
            TextButton(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    context.startSettings(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            }) {
                Text(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        "Izinkan notifikasi"
                    } else {
                        "Buka pengaturan notifikasi"
                    }
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (exactAllowed) {
                "Alarm presisi tersedia."
            } else {
                "Alarm presisi tidak diizinkan. Pengingat memakai jadwal inexact dan bisa tertunda."
            },
            color = subColor,
            fontSize = 11.sp
        )
        if (!exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            TextButton(onClick = {
                context.startSettings(
                    Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }) { Text("Izinkan alarm presisi") }
        }
    }
}

private fun Context.startSettings(intent: Intent) {
    if (this !is ComponentActivity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}

@Composable
private fun AccentEditor(
    game: String,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onApply: (GameAccent) -> Unit
) {
    var primaryHex by rememberSaveable(game) { mutableStateOf(accent.primary.toHex()) }
    var secondaryHex by rememberSaveable(game) { mutableStateOf(accent.secondary.toHex()) }
    val primaryColor = primaryHex.toComposeColor()
    val secondaryColor = secondaryHex.toComposeColor()
    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(game, color = textColor, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(Modifier.size(15.dp).clip(CircleShape).background(accent.primary))
            Spacer(Modifier.width(5.dp))
            Box(Modifier.size(15.dp).clip(CircleShape).background(accent.secondary))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = primaryHex,
            onValueChange = { primaryHex = it.uppercase().take(7) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Primary HEX") },
            singleLine = true,
            isError = primaryColor == null,
            supportingText = if (primaryColor == null) { { Text("Format: #RRGGBB") } } else null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii)
        )
        OutlinedTextField(
            value = secondaryHex,
            onValueChange = { secondaryHex = it.uppercase().take(7) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Secondary HEX") },
            singleLine = true,
            isError = secondaryColor == null,
            supportingText = if (secondaryColor == null) { { Text("Format: #RRGGBB") } } else null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Contoh: #E8B65C", color = subColor, fontSize = 10.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = {
                val defaults = defaultAccents.getValue(game)
                primaryHex = defaults.primary.toHex()
                secondaryHex = defaults.secondary.toHex()
                onApply(defaults)
            }) { Text("Reset") }
            Button(
                onClick = {
                    if (primaryColor != null && secondaryColor != null) onApply(GameAccent(primaryColor, secondaryColor))
                },
                enabled = primaryColor != null && secondaryColor != null
            ) { Text("Apply") }
        }
    }
}

@Composable
private fun GlassCard(
    mode: GlassMode,
    accent: GameAccent,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val (surfaceAlpha, edgeAlpha, glowAlpha, elevation) = when (mode) {
        GlassMode.MINIMAL -> listOf(0.94f, 0.10f, 0.04f, 3f)
        GlassMode.BALANCE -> listOf(0.78f, 0.24f, 0.13f, 8f)
        GlassMode.FULL -> listOf(0.63f, 0.42f, 0.25f, 14f)
    }
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .shadow(elevation.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = surfaceAlpha * 0.19f),
                        Color(0xFF6B8FCD).copy(alpha = surfaceAlpha * 0.08f),
                        Color.White.copy(alpha = surfaceAlpha * 0.035f)
                    )
                )
            )
            .border(
                androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = edgeAlpha + 0.12f),
                            accent.primary.copy(alpha = edgeAlpha),
                            Color.White.copy(alpha = edgeAlpha * 0.35f)
                        )
                    )
                ),
                shape
            )
            .background(accent.primary.copy(alpha = glowAlpha * 0.055f))
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content
    )
}

@Composable
private fun ResourceRing(
    progress: Float,
    value: String,
    suffix: String,
    accent: GameAccent,
    textColor: Color,
    size: Dp = 94.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), label = "resource-ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            val inset = stroke / 2f
            drawArc(
                color = textColor.copy(alpha = 0.10f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(accent.primary, accent.secondary, accent.primary)),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = textColor, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(suffix, color = textColor.copy(alpha = 0.62f), fontSize = 9.sp)
        }
    }
}

@Composable
private fun SmallMetric(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = color.copy(alpha = 0.65f), fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun DemoBadge() {
    Box(
        Modifier
            .clip(CircleShape)
            .background(Color(0xFFFFB547).copy(alpha = 0.15f))
            .border(1.dp, Color(0xFFFFB547).copy(alpha = 0.48f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text("DEMO", color = Color(0xFFFFC46B), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
    }
}

private fun Color.toHex(): String = "#%06X".format(0xFFFFFF and this.value.toLong().toInt())

internal fun parseHexColor(hex: String): Long? {
    val cleaned = hex.removePrefix("#")
    if (cleaned.length != 6 || cleaned.any { it.digitToIntOrNull(16) == null }) return null
    return 0xFF000000L or cleaned.toLong(16)
}

private fun String.toComposeColor(): Color? = parseHexColor(this)?.let { Color(it) }

private data class HoYoLabDependencies(
    val store: HoYoLabCredentialStore,
    val provider: HoYoLabResourceProvider
)

private data class WuwaDependencies(
    val store: WuwaCredentialStore,
    val provider: WuwaLauncherResourceProvider
)

@Composable
private fun ScreenshotImportCard(
    config: ResourceConfig,
    ocrEngine: OcrEngine,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color,
    onSaveValue: suspend (Int) -> Result<Unit>
) {
    val scope = rememberCoroutineScope()
    var parsed by remember { mutableStateOf<ScreenshotParseResult?>(null) }
    var selectedValue by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            parsed = null
            selectedValue = null
            message = null
            error = null
            scope.launch {
                busy = true
                when (val result = withContext(Dispatchers.IO) { ocrEngine.recognize(uri) }) {
                    is OcrResult.Success -> {
                        val reading = ScreenshotValueParser.parse(
                            text = result.text,
                            resourceType = config.resourceType,
                            configuredMaximum = config.maximum
                        )
                        parsed = reading
                        selectedValue = reading.candidates.firstOrNull()?.value
                        if (reading.candidates.isEmpty()) {
                            error = "Nilai ${config.resourceType.toLabel()} tidak ditemukan pada gambar."
                        }
                    }
                    is OcrResult.Failure -> error = result.message
                }
                busy = false
            }
        }
    }

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("Import screenshot (OCR)", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Opsional. Pilih gambar sendiri; OCR berjalan di perangkat dan gambar tidak diunggah atau disimpan. Nilai hanya disimpan setelah dikonfirmasi.",
            color = subColor,
            fontSize = 10.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = !busy
            ) { Text("Pilih gambar") }
            if (busy) {
                Text("Membaca gambar...", color = subColor, fontSize = 11.sp)
            }
        }
        val reading = parsed
        if (reading != null && reading.candidates.isNotEmpty()) {
            Text("Pilih nilai yang terbaca:", color = textColor, fontSize = 11.sp)
            reading.candidates.forEach { candidate ->
                val selected = candidate.value == selectedValue
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) accent.primary.copy(alpha = 0.16f) else subColor.copy(alpha = 0.08f))
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { selectedValue = candidate.value }
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${candidate.value} / ${candidate.maximum ?: config.maximum}",
                            color = if (selected) accent.primary else textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            candidate.rawLine,
                            color = subColor,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
            }
            reading.crystal?.let { crystal ->
                Text("Waveplate Crystal terbaca: $crystal (belum disimpan).", color = subColor, fontSize = 10.sp)
            }
            reading.notes.forEach { note ->
                Text(note, color = subColor, fontSize = 10.sp)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        val value = selectedValue
                        if (value != null) {
                            scope.launch {
                                saving = true
                                onSaveValue(value).fold(
                                    onSuccess = {
                                        message = "Nilai $value tersimpan dari screenshot."
                                        parsed = null
                                        selectedValue = null
                                        error = null
                                    },
                                    onFailure = { error = it.message ?: "Gagal menyimpan nilai." }
                                )
                                saving = false
                            }
                        }
                    },
                    enabled = selectedValue != null && !saving
                ) { Text(if (saving) "Menyimpan..." else "Simpan ${selectedValue ?: ""}") }
                TextButton(
                    onClick = {
                        parsed = null
                        selectedValue = null
                        error = null
                    }
                ) { Text("Batal") }
            }
        }
        if (reading != null && reading.candidates.isEmpty()) {
            reading.notes.forEach { note ->
                Text(note, color = subColor, fontSize = 10.sp)
            }
        }
        message?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        }
    }
}

private fun ResourceType.toLabel(): String = when (this) {
    ResourceType.ORIGINAL_RESIN -> "Resin"
    ResourceType.WAVEPLATE -> "Waveplate"
    ResourceType.WAVEPLATE_CRYSTAL -> "Waveplate Crystal"
}

@Composable
private fun HoYoLabSyncCard(
    store: HoYoLabCredentialStore,
    provider: HoYoLabResourceProvider,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val saved by store.credentials.collectAsState(initial = null)
    var cookieText by rememberSaveable { mutableStateOf("") }
    var uidText by rememberSaveable { mutableStateOf("") }
    var serverName by rememberSaveable { mutableStateOf(HoYoLabServer.ASIA.name) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val server = HoYoLabServer.entries.firstOrNull { it.name == serverName } ?: HoYoLabServer.ASIA

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("HoYoLAB sync", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Endpoint tidak resmi. Cookie sesi disimpan terenkripsi di perangkat ini dan hanya dikirim ke HoYoLAB.",
            color = subColor,
            fontSize = 10.sp
        )
        saved?.let { account ->
            Spacer(Modifier.height(6.dp))
            Text(
                "Akun tersimpan: UID ${account.uid} � server ${account.server.label}",
                color = accent.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = cookieText,
            onValueChange = {
                cookieText = it
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Cookie HoYoLAB (ltuid_v2; ltoken_v2)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = uidText,
            onValueChange = {
                uidText = it.filter(Char::isDigit).take(10)
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("UID Genshin") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(8.dp))
        Text("Server", color = subColor, fontSize = 10.sp)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            HoYoLabServer.entries.forEach { option ->
                val active = option == server
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .background(if (active) accent.primary.copy(alpha = 0.20f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (active) accent.primary else subColor.copy(alpha = 0.25f),
                            CircleShape
                        )
                        .clickable {
                            serverName = option.name
                            message = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        option.label,
                        color = if (active) accent.primary else subColor,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    val cookie = cookieText.trim()
                    val uid = uidText.trim()
                    val validation = when {
                        !HoYoLabCredentials.isValidCookie(cookie) ->
                            "Cookie harus berisi ltuid dan ltoken."
                        !HoYoLabCredentials.UID_PATTERN.matches(uid) ->
                            "UID harus 8-10 digit."
                        else -> null
                    }
                    if (validation != null) {
                        message = validation
                    } else {
                        scope.launch {
                            runCatching { HoYoLabCredentials(cookie, uid, server) }
                                .onSuccess { credentials ->
                                    store.save(credentials)
                                    cookieText = ""
                                    message = "Kredensial tersimpan terenkripsi."
                                }
                                .onFailure { message = it.message ?: "Kredensial tidak valid." }
                        }
                    }
                },
                enabled = !busy
            ) { Text("Simpan") }
            Button(
                onClick = {
                    val credentials = saved
                    if (credentials == null) {
                        message = "Simpan kredensial terlebih dahulu."
                    } else {
                        scope.launch {
                            busy = true
                            val result = withContext(Dispatchers.IO) { provider.sync(credentials) }
                            busy = false
                            message = when (result) {
                                is HoYoLabResult.Success ->
                                    "Sync berhasil: ${result.value.currentValue}/${result.value.maximumValue} Resin."
                                is HoYoLabResult.Failure -> result.error.toMessage()
                            }
                        }
                    }
                },
                enabled = !busy
            ) { Text(if (busy) "Sync..." else "Sync") }
            if (saved != null) {
                TextButton(
                    onClick = {
                        scope.launch {
                            store.clear()
                            message = "Kredensial HoYoLAB dihapus."
                        }
                    }
                ) { Text("Hapus") }
            }
        }
        message?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
    }
}

private fun HoYoLabError.toMessage(): String = when (this) {
    is HoYoLabError.SessionExpired ->
        "Sesi HoYoLAB kedaluwarsa (kode $retcode). Tempel cookie baru."
    is HoYoLabError.ServerRejected ->
        "HoYoLAB menolak permintaan (kode $retcode): $message"
    is HoYoLabError.MalformedResponse ->
        "Respons HoYoLAB tidak dikenali: $detail"
    is HoYoLabError.Transport ->
        "Koneksi gagal: $detail"
    is HoYoLabError.Storage ->
        "Penyimpanan gagal: $detail"
}

@Composable
private fun WuwaSyncCard(
    store: WuwaCredentialStore,
    provider: WuwaLauncherResourceProvider,
    accent: GameAccent,
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val saved by store.credentials.collectAsState(initial = null)
    var oauthText by rememberSaveable { mutableStateOf("") }
    var playerIdText by rememberSaveable { mutableStateOf("") }
    var regionName by rememberSaveable { mutableStateOf(WuwaRegion.ASIA.name) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val region = WuwaRegion.entries.firstOrNull { it.name == regionName } ?: WuwaRegion.ASIA

    GlassCard(glassMode, accent, Modifier.fillMaxWidth()) {
        Text("Kuro launcher sync", color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Endpoint tidak resmi. oauthCode disimpan terenkripsi di perangkat ini dan hanya dikirim ke server launcher Kuro.",
            color = subColor,
            fontSize = 10.sp
        )
        saved?.let { account ->
            Spacer(Modifier.height(6.dp))
            Text(
                "Akun tersimpan: UID ${account.playerId} - region ${account.region.label}",
                color = accent.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = oauthText,
            onValueChange = {
                oauthText = it.trim()
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("oauthCode launcher") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = playerIdText,
            onValueChange = {
                playerIdText = it.filter(Char::isDigit).take(20)
                message = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("UID pemain") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(8.dp))
        Text("Region", color = subColor, fontSize = 10.sp)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            WuwaRegion.entries.forEach { option ->
                val active = option == region
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(CircleShape)
                        .background(if (active) accent.primary.copy(alpha = 0.20f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (active) accent.primary else subColor.copy(alpha = 0.25f),
                            CircleShape
                        )
                        .clickable {
                            regionName = option.name
                            message = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        option.label,
                        color = if (active) accent.primary else subColor,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    val oauth = oauthText.trim()
                    val playerId = playerIdText.trim()
                    val validation = when {
                        !WuwaLauncherCredentials.isValidOauthCode(oauth) ->
                            "oauthCode tidak valid."
                        !WuwaLauncherCredentials.isValidPlayerId(playerId) ->
                            "UID harus berupa angka."
                        else -> null
                    }
                    if (validation != null) {
                        message = validation
                    } else {
                        scope.launch {
                            runCatching { WuwaLauncherCredentials(oauth, playerId, region) }
                                .onSuccess { credentials ->
                                    store.save(credentials)
                                    oauthText = ""
                                    message = "Kredensial tersimpan terenkripsi."
                                }
                                .onFailure { message = it.message ?: "Kredensial tidak valid." }
                        }
                    }
                },
                enabled = !busy
            ) { Text("Simpan") }
            Button(
                onClick = {
                    val credentials = saved
                    if (credentials == null) {
                        message = "Simpan kredensial terlebih dahulu."
                    } else {
                        scope.launch {
                            busy = true
                            val result = withContext(Dispatchers.IO) { provider.sync(credentials) }
                            busy = false
                            message = when (result) {
                                is WuwaResult.Success ->
                                    "Sync berhasil: ${result.value.currentValue}/${result.value.maximumValue} Waveplate."
                                is WuwaResult.Failure -> result.error.toMessage()
                            }
                        }
                    }
                },
                enabled = !busy
            ) { Text(if (busy) "Sync..." else "Sync") }
            if (saved != null) {
                TextButton(
                    onClick = {
                        scope.launch {
                            store.clear()
                            message = "Kredensial Kuro dihapus."
                        }
                    }
                ) { Text("Hapus") }
            }
        }
        message?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = subColor, fontSize = 11.sp)
        }
    }
}

private fun WuwaError.toMessage(): String = when (this) {
    is WuwaError.InvalidToken ->
        "Token launcher tidak valid (kode $code). Ambil oauthCode baru dari launcher PC."
    is WuwaError.ServerRejected ->
        "Server Kuro menolak permintaan (kode $code): $message"
    is WuwaError.Retrying ->
        "Server Kuro sedang menyiapkan data (kode $code). Coba lagi."
    WuwaError.RateLimited ->
        "Permintaan dibatasi (HTTP 429). Tunggu lalu coba lagi."
    is WuwaError.MalformedResponse ->
        "Respons Kuro tidak dikenali: $detail"
    is WuwaError.Transport ->
        "Koneksi gagal: $detail"
    is WuwaError.Storage ->
        "Penyimpanan gagal: $detail"
}
